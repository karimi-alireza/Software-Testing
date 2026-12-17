package com.example.screenlog.architecture;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RestController;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noFields;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;

class ArchitectureTest {
    private static final JavaClasses APPLICATION = new ClassFileImporter()
            .withImportOption(new ImportOption.DoNotIncludeTests())
            .importPackages("com.example.screenlog");

    @Test
    void layeredArchitectureIsRespected() {
        layeredArchitecture().consideringOnlyDependenciesInLayers()
                .layer("Controllers").definedBy("..web.controller..")
                .layer("Services").definedBy("..service..")
                .layer("Repositories").definedBy("..repository..")
                .layer("Domain").definedBy("..domain..")
                .whereLayer("Controllers").mayOnlyAccessLayers("Services", "Domain")
                .whereLayer("Services").mayOnlyAccessLayers("Repositories", "Domain")
                .whereLayer("Repositories").mayOnlyAccessLayers("Domain")
                .whereLayer("Domain").mayNotAccessAnyLayer()
                .check(APPLICATION);
    }

    @Test
    void repositoryClassesHaveConsistentNames() {
        classes().that().resideInAPackage("..repository..")
                .should().haveSimpleNameEndingWith("Repository")
                .check(APPLICATION);
    }

    @Test
    void mvcControllersLiveInTheControllerPackage() {
        classes().that().areAnnotatedWith(Controller.class)
                .or().areAnnotatedWith(RestController.class)
                .should().resideInAPackage("..web.controller..")
                .check(APPLICATION);
    }

    @Test
    void servicesDoNotUseFieldInjection() {
        noFields().that().areDeclaredInClassesThat().resideInAPackage("..service..")
                .should().beAnnotatedWith(Autowired.class)
                .check(APPLICATION);
    }
}
