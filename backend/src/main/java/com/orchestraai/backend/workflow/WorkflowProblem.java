package com.orchestraai.backend.workflow;

/** One reason a workflow is refused. path is a JSON Pointer into the workflow, e.g. /nodes/2/params/provider. */
record WorkflowProblem(String path, String message) {

}
