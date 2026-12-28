package dev.forge.playground;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noMembers;
import static com.tngtech.archunit.library.GeneralCodingRules.NO_CLASSES_SHOULD_ACCESS_STANDARD_STREAMS;
import static com.tngtech.archunit.library.freeze.FreezingArchRule.freeze;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaAnnotation;
import com.tngtech.archunit.core.domain.JavaFieldAccess;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import jakarta.persistence.Version;
import org.springframework.data.repository.Repository;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * The architecture rules of this application, as tests. Changes to this file, to archunit.properties and to the
 * freeze store need the architect's review (CODEOWNERS); Forge's droids cannot change them at all.
 */
@AnalyzeClasses(packages = "dev.forge.playground", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTests {

    /** Layering. Today's controllers still call the repository (until issue #5): frozen, so no NEW violations. */
    @ArchTest
    static final ArchRule controllers_do_not_use_repositories = freeze(
            noClasses().that().areAnnotatedWith(RestController.class)
                    .should().dependOnClassesThat().areAssignableTo(Repository.class)
                    .because("controllers go through a service (issue #5)"));

    /** Validation lives in Bean Validation annotations only, never in code that throws from a request record. */
    @ArchTest
    static final ArchRule request_records_do_not_throw =
            noClasses().that().haveSimpleNameEndingWith("Request")
                    .should().dependOnClassesThat().areAssignableTo(Throwable.class)
                    .because("validate with annotations; a throw while Jackson builds the record is not a field error");

    /** JPA manages @Version fields; code that sets them (including field initializers) fights the framework. */
    @ArchTest
    static final ArchRule version_fields_are_managed_by_jpa = freeze(
            noClasses().should().setFieldWhere(DescribedPredicate.describe("a @Version field",
                            (JavaFieldAccess access) -> access.getTarget().resolveMember()
                                    .map(field -> field.isAnnotatedWith(Version.class)).orElse(false)))
                    .because("JPA increments @Version itself"));

    /**
     * Errors become ProblemDetail in one place (issue #6). A controller-local handler shadows it for that controller
     * only, so the same error looks different on different endpoints (found in issue #26).
     */
    @ArchTest
    static final ArchRule exception_handlers_live_in_the_controller_advice =
            methods().that().areAnnotatedWith(ExceptionHandler.class)
                    .should().beDeclaredInClassesThat().areAnnotatedWith(RestControllerAdvice.class)
                    .because("GlobalExceptionHandler maps every error to ProblemDetail; extend it instead");

    /** Debug prints passed every test (found in review, issue #29). Also forbids printStackTrace(). */
    @ArchTest
    static final ArchRule no_standard_streams =
            NO_CLASSES_SHOULD_ACCESS_STANDARD_STREAMS.because("production code logs with SLF4J, or not at all");

    /**
     * columnDefinition is raw SQL for one database and breaks when the database changes (issues #8, #29). A default
     * for rows inserted with plain SQL is fine: use Hibernate's @ColumnDefault.
     */
    @ArchTest
    static final ArchRule no_database_specific_column_types =
            noMembers().should().beAnnotatedWith(DescribedPredicate.describe("an explicit columnDefinition",
                            (JavaAnnotation<?> annotation) ->
                                    annotation.tryGetExplicitlyDeclaredProperty("columnDefinition").isPresent()))
                    .because("the column type comes from the Java type; use @ColumnDefault for a default value");

    @ArchTest
    static final ArchRule jackson_3_only =
            noClasses().should().dependOnClassesThat().resideInAPackage("com.fasterxml.jackson.databind..")
                    .because("Spring Boot 4 uses Jackson 3 (tools.jackson)");

    @ArchTest
    static final ArchRule jakarta_not_javax =
            noClasses().should().dependOnClassesThat().resideInAnyPackage("javax.persistence..", "javax.validation..")
                    .because("Spring Boot 4 uses the Jakarta APIs");
}
