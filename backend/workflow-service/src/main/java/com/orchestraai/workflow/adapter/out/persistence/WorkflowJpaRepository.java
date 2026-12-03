package com.orchestraai.workflow.adapter.out.persistence;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

interface WorkflowJpaRepository extends JpaRepository<WorkflowEntity, UUID> {

}
