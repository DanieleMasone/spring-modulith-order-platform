package com.example.orderplatform;

import static io.github.danielemasone.archrules.PackageSelector.optional;
import static io.github.danielemasone.archrules.PackageSelector.required;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import io.github.danielemasone.archrules.DependencyRules;
import io.github.danielemasone.archrules.PackageBoundaries;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

class ApplicationModulesTest {

    private static final String BASE_PACKAGE = "com.example.orderplatform";

    private final ApplicationModules modules = ApplicationModules.of(
            OrderPlatformApplication.class,
            JavaClass.Predicates.resideInAPackage("..generated.."));
    private final JavaClasses productionClasses = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages(BASE_PACKAGE);

    @Test
    void verifiesApplicationModuleBoundaries() {
        modules.verify();
    }

    @Test
    void domainPackagesStayFrameworkIndependent() {
        DependencyRules.keepDomainIndependent(
                BASE_PACKAGE + "..",
                List.of(
                        required(BASE_PACKAGE + ".customers.domain.."),
                        required(BASE_PACKAGE + ".orders.domain.."),
                        required(BASE_PACKAGE + ".payments.domain.."),
                        required(BASE_PACKAGE + ".notifications.domain.."),
                        optional("..domain..")),
                List.of(
                        optional(BASE_PACKAGE + ".generated.."),
                        optional("..infrastructure.."),
                        optional("..application..")),
                List.of("org.springframework..", "jakarta.persistence..", "org.hibernate.."))
                .check(productionClasses);
    }

    @Test
    void applicationPackagesDoNotDependOnInfrastructureAdapters() {
        PackageBoundaries.forbidInternalDependencies(
                List.of(
                        BASE_PACKAGE + ".customers.application..",
                        BASE_PACKAGE + ".pricing.application..",
                        BASE_PACKAGE + ".orders.application..",
                        BASE_PACKAGE + ".payments.application..",
                        BASE_PACKAGE + ".notifications.application..",
                        "..application.."),
                List.of(
                        BASE_PACKAGE + ".customers.infrastructure..",
                        BASE_PACKAGE + ".pricing.infrastructure..",
                        BASE_PACKAGE + ".orders.infrastructure..",
                        BASE_PACKAGE + ".payments.infrastructure..",
                        BASE_PACKAGE + ".notifications.infrastructure..",
                        "..infrastructure.."))
                .check(productionClasses);
    }
}
