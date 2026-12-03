package com.orchestraai.workflow.application;

import java.util.UUID;

public class WorkflowNotFoundException extends RuntimeException {

	WorkflowNotFoundException(UUID id) {
		super("No workflow " + id);
	}

}
