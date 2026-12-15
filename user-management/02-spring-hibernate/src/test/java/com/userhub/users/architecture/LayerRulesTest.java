package com.userhub.users.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import jakarta.persistence.Entity;

@AnalyzeClasses(packages = "com.userhub.users", importOptions = ImportOption.DoNotIncludeTests.class)
class LayerRulesTest {

    private static final String ROOT = "com.userhub.users.";

    @ArchTest
    static final ArchRule layers = layeredArchitecture().consideringOnlyDependenciesInLayers()
            .layer("Controllers").definedBy(ROOT + "web.controller..")
            .layer("Services").definedBy(ROOT + "service..")
            .layer("Repositories").definedBy(ROOT + "repository..")
            .layer("Security").definedBy(ROOT + "security..", ROOT + "config.security..")
            .layer("Startup and health").definedBy(ROOT + "bootstrap..", ROOT + "health..")

            .whereLayer("Controllers").mayNotBeAccessedByAnyLayer()
            .whereLayer("Services").mayOnlyBeAccessedByLayers("Controllers", "Security", "Startup and health")
            .whereLayer("Repositories").mayOnlyBeAccessedByLayers("Services", "Security");

    @ArchTest
    static final ArchRule controllersDoNotTouchEntities = noClasses()
            .that().resideInAPackage(ROOT + "web..")
            .should().dependOnClassesThat().areAnnotatedWith(Entity.class)
            .because("controllers get and return DTOs; the service maps entities");

    @ArchTest
    static final ArchRule modelAndRepositoriesStayPlain = noClasses()
            .that().resideInAnyPackage(ROOT + "model..", ROOT + "repository..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    ROOT + "service..", ROOT + "web..", ROOT + "security..", "jakarta.servlet..")
            .because("entities and repositories are used by services, not the other way round");

    @ArchTest
    static final ArchRule servicesDoNotUseTheWebLayer = noClasses()
            .that().resideInAPackage(ROOT + "service..")
            .should().dependOnClassesThat().resideInAnyPackage(ROOT + "web..", "jakarta.servlet..",
                    "org.springframework.http..")
            .because("a service can be called from a controller, a test or a scheduled job alike");

    @ArchTest
    static final ArchRule noCyclesBetweenFeatures = slices()
            .matching(ROOT + "service.(*)..")
            .should().beFreeOfCycles();
}
