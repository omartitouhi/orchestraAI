# ADR-001 : architecture en deux services

- **Statut :** acceptée
- **Date :** 2026-12-02
- **Issue :** #8
- **Complétée par :** [ADR-002](0002-microservices-clean-architecture.md) (le backend Java est découpé en microservices)

## Contexte

ORCHESTRA AI exécute des workflows qui mélangent des appels à des modèles de langage et des actions réelles : appels d'outils MCP, envoi de messages, écriture de données. Les workflows peuvent être écrits à la main ou générés à partir d'un prompt.

Un modèle de langage peut se tromper, inventer un paramètre ou être manipulé par le contenu qu'il lit (injection de prompt). Le principe directeur du projet est donc : **l'IA propose, un moteur de règles décide**. Il faut que ce principe tienne dans l'architecture elle-même, et pas seulement dans le code : un défaut dans la partie IA ne doit pas suffire pour déclencher une action.

Deux familles de besoins tirent dans des directions différentes :

- **Décider et exécuter** : API, persistance, validation du graphe, moteur de règles, exécution pas à pas, approbations, appels MCP. Il faut du typage fort, des transactions et un code facile à tester.
- **Proposer** : analyse de la demande, clarification, génération de workflows, appels aux modèles. L'écosystème Python est le plus riche ici (LiteLLM, outils d'évaluation et de statistiques).

## Décision

Le système est découpé en deux services, et **la frontière de sécurité entre l'IA et les actions est la frontière entre ces deux services**.

```mermaid
flowchart LR
    UI[Frontend React] -- REST + SSE --> BE[Backend Java / Spring Boot]
    BE -- JSONB / Flyway --> DB[(PostgreSQL)]
    BE -- REST, réseau interne --> AI[Service IA Python / FastAPI]
    AI -- LiteLLM --> LLM[OpenRouter / Ollama]
    BE -- SDK Java MCP --> MCP[Serveurs MCP]
```

- **Backend Java (Spring Boot)** : décide et exécute. Il possède la base de données, valide chaque workflow, applique les règles, exécute les nœuds, demande les approbations et est le seul à appeler les serveurs MCP.
- **Service IA Python (FastAPI)** : propose. Il reçoit du texte et renvoie du texte ou un workflow en JSON. Il appelle les modèles et rien d'autre.

Le service IA n'a **aucun accès aux outils ni à la base** :

- il ne reçoit ni URL ni identifiants de base de données ;
- il ne peut pas joindre PostgreSQL : dans `docker-compose.yml`, la base est seule avec le backend sur le réseau `data`, déclaré `internal` ; le service IA est seul avec le backend sur le réseau `ai` ;
- il n'a pas de client MCP, et la passerelle MCP vit dans le backend ;
- il n'a pas de port publié : seul le backend l'appelle ;
- ce qu'il renvoie n'est jamais exécuté tel quel. Un workflow proposé passe par la validation du schéma (`schemas/workflow.schema.json`), les règles de graphe et le moteur de règles du backend, comme un workflow écrit à la main.

Une sortie de modèle malveillante ou fausse peut donc, au pire, produire une proposition refusée. Elle ne peut pas déclencher d'action.

## Choix figés

| Sujet | Choix | Raison |
| --- | --- | --- |
| Stockage des workflows | PostgreSQL, colonne JSONB, migrations Flyway | Le workflow reste le document JSON du schéma, sans mapping objet-relationnel à maintenir ; Flyway versionne le schéma de la base |
| Frontend ↔ backend | REST, plus SSE pour suivre une exécution en direct | SSE suffit pour un flux serveur → client et passe par HTTP standard ; pas besoin de WebSocket |
| Backend ↔ service IA | REST sur le réseau interne | Simple à tester (`MockRestServiceServer` côté Java, FastAPI `TestClient` côté Python) |
| Appels aux modèles | LiteLLM dans le service IA ; OpenRouter pour les modèles cloud, Ollama pour les modèles locaux | Une seule interface pour tous les fournisseurs ; changer de modèle revient à changer `LLM_MODEL` |
| Outils | SDK Java MCP dans le backend | L'appel d'outil reste du côté qui décide |
| Moteur d'exécution | Moteur maison dans le backend | Le contrôle pas à pas (règles avant chaque nœud, nœuds sensibles, approbations, coût maximal) est le cœur du projet et doit être visible et mesurable |

## Conséquences

**Positives**

- Le principe « l'IA propose, le moteur décide » est vérifiable : il suffit de regarder ce que le service IA peut joindre.
- Chaque service se teste seul. La CI simule les modèles et ne dépense jamais de budget API.
- Le service IA peut changer de modèle ou de fournisseur sans toucher au backend.

**Négatives**

- Deux langages, deux chaînes de build et un appel réseau de plus par appel de modèle.
- Le contrat entre les services doit rester synchronisé : le schéma du workflow est la seule source de vérité, et les deux côtés le testent.
- **PostgreSQL n'est plus publié sur la machine hôte.** Séparer les réseaux ne suffisait pas : sous Docker Desktop, un conteneur joint encore une base d'un autre réseau par son adresse IP, et il joint aussi les ports publiés sur l'hôte. Seul un réseau `internal` coupe ces deux chemins, et Docker ne publie pas de port sur un tel réseau. Pour lancer le backend hors de Docker, il faut donc une PostgreSQL locale sur `localhost:5432`.
- **Limite connue :** Docker Desktop donne à chaque conteneur l'adresse `host.docker.internal`, qui mène à tous les services de la machine hôte (elle sert aussi à joindre Ollama). Le service IA peut donc joindre une base installée directement sur l'hôte. Cette limite vient de l'environnement de développement ; en déploiement (phase 5, k3s), des NetworkPolicies Kubernetes devront limiter les sorties du service IA à OpenRouter et Ollama.

## Alternatives écartées

- **Un seul service Java** (Spring AI ou LangChain4j) : une seule stack, mais la frontière IA / actions ne serait plus qu'une convention dans le même processus, et l'outillage Python pour les modèles et l'évaluation serait perdu.
- **Un seul service Python** (FastAPI + framework d'agents) : rapide à démarrer, mais le code qui appelle les modèles et celui qui exécute les outils partageraient le même processus et les mêmes droits.
- **Un agent qui appelle lui-même les outils** (function calling direct vers MCP) : c'est le modèle qui déciderait des actions, l'inverse du principe directeur.
- **Un moteur de workflow existant** (Temporal, Camunda, n8n) : robuste, mais les règles, les nœuds sensibles et la clarification devraient s'adapter à son modèle, et l'apport du projet serait moins visible et plus difficile à mesurer.
