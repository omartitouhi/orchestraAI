package com.orchestraai.backend.workflow;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

interface WorkflowRepository extends JpaRepository<Workflow, UUID> {

}
