# ADR-002 : backend Java en microservices, clean architecture dans chaque service

- **Statut :** acceptée
- **Date :** 2026-12-03
- **Complète :** [ADR-001](0001-architecture-deux-services.md) (le principe « l'IA propose, le moteur décide » et l'isolation du service IA restent valables)
- **Tâche :** ORCH-75

## Contexte

ADR-001 sépare le système en deux : un backend Java qui décide et exécute, un service IA Python qui propose. Le backend Java était un seul service : au 3 décembre 2026, il contient l'API des workflows (CRUD, JSONB, validation du schéma et du graphe) et un premier appel au service IA.

Il va recevoir des responsabilités très différentes : stocker et valider les workflows, exécuter les graphes pas à pas (règles, approbations, coût maximal, suivi en direct), appeler les serveurs MCP. L'étudiant a choisi de découper ce backend en microservices dès maintenant, et d'organiser chaque service selon la clean architecture, pendant que le code est encore petit.

## Décision

### Les services

```mermaid
flowchart LR
    UI[Frontend React] --> GW[api-gateway]
    GW --> WF[workflow-service]
    GW --> EX[execution-service]
    EX -- lit le workflow au démarrage d'une exécution --> WF
    EX --> MCP[mcp-gateway]
    EX -- appels de modèles --> AI[ai-service Python]
    WF --> DB[(PostgreSQL, schéma workflow)]
    MCP --> SRV[Serveurs MCP]
```

| Service | Responsabilité | Données |
| --- | --- | --- |
| `api-gateway` | Seul point d'entrée du frontend ; route `/workflows/**` vers workflow-service, `/hello` et plus tard `/runs/**` vers execution-service | Aucune |
| `workflow-service` | Workflows : CRUD, validation du schéma, règles de graphe | Schéma `workflow` |
| `execution-service` | Moteur d'exécution : règles avant chaque nœud, nœuds sensibles, approbations, coût, suivi en direct (SSE) ; appelle le service IA pour les nœuds `llm` | Schéma `execution` (quand le moteur arrivera) |
| `mcp-gateway` | Seul service qui appelle les serveurs MCP ; vérifie les arguments contre le schéma de chaque outil | Registre des serveurs (plus tard) |
| `ai-service` (Python, inchangé) | Propose : texte ou workflow en JSON. N'appelle que les modèles | Aucune |

Règles :

- **Une base par service.** En local, une seule PostgreSQL avec un schéma par service ; aucun service ne lit le schéma d'un autre. Flyway tourne dans chaque service sur son propre schéma.
- **REST entre les services.** Pas de messagerie (Kafka, RabbitMQ) tant qu'aucun besoin réel ne l'impose.
- **Une exécution travaille sur une copie.** execution-service lit le workflow une fois, au démarrage, et garde cette copie : modifier le workflow pendant une exécution ne la change pas.
- **Le principe d'ADR-001 se resserre.** Seul execution-service décide d'une action, et seul mcp-gateway peut la faire. Le service IA ne joint toujours ni la base ni les outils. Pour la création par prompt (phase 3), c'est workflow-service qui demandera une proposition au service IA, et la proposition passera par la même validation qu'un workflow écrit à la main.
- **Réseaux Docker.** `default` : frontend et api-gateway ; `services` : api-gateway et les services Java ; `data` (internal) : PostgreSQL et les services qui ont une base ; `ai` : le service IA et execution-service.

### Clean architecture dans chaque service

Les dépendances vont toujours vers l'intérieur :

```
domain        modèle et règles métier ; ni Spring, ni JPA, ni HTTP
application   cas d'usage ; définit les ports (interfaces) dont il a besoin
adapter/in    entrées : contrôleurs REST
adapter/out   sorties : JPA/PostgreSQL, clients HTTP, bibliothèques (validation JSON Schema)
config        assemblage Spring : crée les cas d'usage et branche les adaptateurs
```

- `domain` et `application` ne dépendent pas de Spring : les cas d'usage sont créés par des classes `@Configuration`, pas annotés `@Service`.
- L'entité JPA est un adaptateur, séparé de l'objet du domaine.
- Un test ArchUnit dans chaque service vérifie ces règles à chaque build.
- **Exception assumée :** le domaine de workflow-service utilise `JsonNode` (Jackson). Un workflow *est* un document JSON (ADR-001 : JSONB, contrat = `workflow.schema.json`) ; le recopier dans un modèle objet complet ferait deux sources de vérité.

### Versions

Spring Cloud Gateway n'existe pas pour Spring Boot 4.1 : le train Spring Cloud 2026.0.0 vise Spring Boot 4.2. Tout le backend passe donc à **Spring Boot 4.2.0 + Spring Cloud 2026.0.0** (sortis le 19 novembre 2026). Le build est un projet Maven multi-modules dans `backend/`, avec un module par service et un seul Dockerfile paramétré par le nom du service.

## Conséquences

**Positives**

- Chaque service se construit, se teste, se déploie et monte en charge seul ; le volet DevOps (k3s, Helm, une image par service sur GHCR) a un vrai sujet.
- Les frontières métier sont visibles dans le dépôt et vérifiées par les tests ArchUnit.
- Le moteur et les outils sont isolés du stockage : la surface qui peut déclencher une action est plus petite.

**Négatives**

- Quatre JVM au lieu d'une : plus de mémoire en local (environ 300 Mo chacune) et un démarrage plus long.
- Des appels réseau entre services, donc des pannes partielles à gérer (délais, erreurs 502 claires).
- Les contrats entre services (API REST) doivent rester synchronisés ; des tests de contrat seront nécessaires quand execution-service consommera workflow-service.
- Plus de configuration : un module, une route et un service Compose par service.
- execution-service et mcp-gateway démarrent presque vides : leur code arrivera avec le moteur (ORCH-15) et la phase 2.

## Alternatives écartées

- **Monolithe modulaire** (un seul service Java découpé en modules, Spring Modulith) : moins coûteux, mais ce ne sont pas des services déployables séparément.
- **Découpage progressif** (créer chaque service au moment où on écrit sa fonction) : recommandé pour son coût, écarté par l'étudiant, qui préfère poser l'architecture cible dès maintenant.
- **Messagerie entre services dès le départ** : aucun besoin aujourd'hui ; REST suffit et se teste plus simplement.
- **Garder Spring Boot 4.1 sans passerelle Spring Cloud** (routage par le proxy Vite ou nginx) : il faudrait refaire le routage pour le déploiement ; la passerelle sert aussi en k3s.
