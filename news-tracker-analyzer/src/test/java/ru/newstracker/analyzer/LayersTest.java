package ru.newstracker.analyzer;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.Test;

class LayersTest {
    @Test
    void dependenciesFlowInward() {
        var root = getClass().getPackageName();
        var classes =
                new ClassFileImporter()
                        .withImportOption(new ImportOption.DoNotIncludeTests())
                        .importPackages(root);
        noClasses()
                .that()
                .resideInAPackage("..domain..")
                .should()
                .dependOnClassesThat()
                .resideInAnyPackage(
                        "org.springframework..",
                        "io.micrometer..",
                        "..application..",
                        "..storage..",
                        "..producer..",
                        "..consumer..",
                        "..job..")
                .check(classes);
        noClasses()
                .that()
                .resideInAnyPackage("..job..", "..application..", "..api..", "..consumer..")
                .should()
                .dependOnClassesThat()
                .resideInAnyPackage(
                        "org.springframework.jdbc..",
                        "org.springframework.data.redis..",
                        "org.springframework.kafka.core..",
                        "java.sql..",
                        "java.net.http..")
                .check(classes);
        noClasses()
                .that()
                .resideInAnyPackage("..job..", "..api..", "..consumer..")
                .should()
                .dependOnClassesThat()
                .resideInAnyPackage("..storage..", "..producer..", "..moex..", "..source..")
                .check(classes);
        noClasses()
                .that()
                .resideOutsideOfPackage("..intelligence.gateway..")
                .should()
                .dependOnClassesThat()
                .resideInAnyPackage("java.net.http..", "org.springframework.web.client..")
                .check(classes);
        slices().matching(root + ".(*)..").should().beFreeOfCycles().check(classes);
    }
}
