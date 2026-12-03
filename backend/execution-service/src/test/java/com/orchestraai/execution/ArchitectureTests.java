package com.orchestraai.execution;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/** Clean architecture rules (ADR-002): dependencies only point inwards. */
@AnalyzeClasses(packages = "com.orchestraai.execution", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTests {

	private static final String[] FRAMEWORKS = { "org.springframework..", "jakarta..", "org.hibernate.." };

	@ArchTest
	static final ArchRule domainDependsOnNothingOutside = noClasses().that()
		.resideInAPackage("..domain..")
		.should()
		.dependOnClassesThat()
		.resideInAnyPackage("..application..", "..adapter..", "..config..")
		.orShould()
		.dependOnClassesThat()
		.resideInAnyPackage(FRAMEWORKS)
		.allowEmptyShould(true); // the domain arrives with the engine (ORCH-15)

	@ArchTest
	static final ArchRule applicationIgnoresAdaptersAndFrameworks = noClasses().that()
		.resideInAPackage("..application..")
		.should()
		.dependOnClassesThat()
		.resideInAnyPackage("..adapter..", "..config..")
		.orShould()
		.dependOnClassesThat()
		.resideInAnyPackage(FRAMEWORKS);

	@ArchTest
	static final ArchRule inputAdaptersIgnoreOutputAdapters = noClasses().that()
		.resideInAPackage("..adapter.in..")
		.should()
		.dependOnClassesThat()
		.resideInAPackage("..adapter.out..");

	@ArchTest
	static final ArchRule outputAdaptersIgnoreInputAdapters = noClasses().that()
		.resideInAPackage("..adapter.out..")
		.should()
		.dependOnClassesThat()
		.resideInAPackage("..adapter.in..");

}
