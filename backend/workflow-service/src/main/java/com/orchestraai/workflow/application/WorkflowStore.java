package com.orchestraai.workflow.application;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.orchestraai.workflow.domain.Workflow;

/** Output port: where workflows are kept. */
public interface WorkflowStore {

	Workflow save(Workflow workflow);

	List<Workflow> findAll();

	Optional<Workflow> findById(UUID id);

	void deleteById(UUID id);

}
