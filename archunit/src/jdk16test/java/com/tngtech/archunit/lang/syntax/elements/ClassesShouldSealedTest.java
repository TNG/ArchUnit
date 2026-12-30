package com.tngtech.archunit.lang.syntax.elements;

import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Stream;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.EvaluationResult;
import com.tngtech.archunit.lang.conditions.ArchConditions;
import com.tngtech.archunit.lang.syntax.elements.testobjects.SealedHierarchies;
import com.tngtech.archunit.lang.syntax.elements.testobjects.SealedHierarchies.EnumWithConstantBodies;
import com.tngtech.archunit.lang.syntax.elements.testobjects.SealedHierarchies.EnumWithSomeConstantBodies;
import com.tngtech.archunit.lang.syntax.elements.testobjects.SealedHierarchies.FinalClass;
import com.tngtech.archunit.lang.syntax.elements.testobjects.SealedHierarchies.FinalSubclass;
import com.tngtech.archunit.lang.syntax.elements.testobjects.SealedHierarchies.NonSealedSubclass;
import com.tngtech.archunit.lang.syntax.elements.testobjects.SealedHierarchies.PlainEnum;
import com.tngtech.archunit.lang.syntax.elements.testobjects.SealedHierarchies.RecordImplementingRegularInterface;
import com.tngtech.archunit.lang.syntax.elements.testobjects.SealedHierarchies.RegularClass;
import com.tngtech.archunit.lang.syntax.elements.testobjects.SealedHierarchies.RegularInterface;
import com.tngtech.archunit.lang.syntax.elements.testobjects.SealedHierarchies.SealedPermittingNoRecord;
import com.tngtech.archunit.lang.syntax.elements.testobjects.SealedHierarchies.SealedPermittingOnlyRecords;
import com.tngtech.archunit.lang.syntax.elements.testobjects.SealedHierarchies.SealedPermittingRecordAndNonRecord;
import com.tngtech.archunit.lang.syntax.elements.testobjects.SealedHierarchies.SealedSubclass;
import com.tngtech.archunit.lang.syntax.elements.testobjects.SomeRecord;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import static com.tngtech.archunit.core.domain.JavaClass.Predicates.simpleName;
import static com.tngtech.archunit.core.domain.TestUtils.importClasses;
import static com.tngtech.archunit.lang.conditions.ArchPredicates.are;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.lang.syntax.elements.ClassesShouldTest.singleLineFailureReportOf;
import static com.tngtech.archunit.testutil.Assertions.assertThat;
import static java.util.regex.Pattern.quote;
import static org.junit.jupiter.params.provider.Arguments.arguments;

class ClassesShouldSealedTest {
    // all test classes are nested within SealedHierarchies
    private static final String LOCATION_PATTERN = quote("(SealedHierarchies.java:0)");

    static Stream<Arguments> be_sealed() {
        return Stream.of(
                arguments(classes().should().beSealed()),
                arguments(classes().should(ArchConditions.beSealed())));
    }

    @ParameterizedTest
    @MethodSource
    void be_sealed(ArchRule rule) {
        EvaluationResult result = rule.evaluate(importClasses(SealedPermittingOnlyRecords.class, RegularClass.class));

        assertThat(singleLineFailureReportOf(result))
                .contains("classes should be sealed")
                .containsPattern(String.format("Class <%s> is not sealed in %s",
                        quote(RegularClass.class.getName()), LOCATION_PATTERN))
                .doesNotContain(SealedPermittingOnlyRecords.class.getName());
    }

    static Stream<Arguments> not_be_sealed() {
        return Stream.of(
                arguments(classes().should().notBeSealed()),
                arguments(classes().should(ArchConditions.notBeSealed())));
    }

    @ParameterizedTest
    @MethodSource
    void not_be_sealed(ArchRule rule) {
        EvaluationResult result = rule.evaluate(importClasses(SealedPermittingOnlyRecords.class, RegularClass.class));

        assertThat(singleLineFailureReportOf(result))
                .contains("classes should not be sealed")
                .containsPattern(String.format("Class <%s> is sealed in %s",
                        quote(SealedPermittingOnlyRecords.class.getName()), LOCATION_PATTERN))
                .doesNotContain(RegularClass.class.getName());
    }

    /**
     * The behavior matrix: every kind of class is checked by
     * {@code onlyPermitSubclassesThat(..)} and {@code permitAnySubclassThat(..)},
     * each via the fluent API, via a {@link DescribedPredicate} and via {@link ArchConditions}.
     */
    static Stream<Arguments> permitted_subclasses_matrix() {
        return Stream.of(
                // kind, classes to check, matched permitted subclasses, only passes, any passes
                arguments("sealed, all permitted subclasses match",
                        imported(SealedPermittingOnlyRecords.class), Matching.RECORDS, true, true),
                arguments("sealed, some permitted subclasses match",
                        imported(SealedPermittingRecordAndNonRecord.class), Matching.RECORDS, false, true),
                arguments("sealed, no permitted subclass matches",
                        imported(SealedPermittingNoRecord.class), Matching.RECORDS, false, false),
                arguments("sealed, only a transitively permitted subclass matches",
                        imported(SealedPermittingNoRecord.class), Matching.TRANSITIVELY_PERMITTED_SUBCLASS, false, false),
                arguments("final class",
                        imported(FinalClass.class), Matching.RECORDS, true, false),
                arguments("record (final)",
                        imported(SomeRecord.class), Matching.RECORDS, true, false),
                arguments("enum without constant bodies (final)",
                        imported(PlainEnum.class), Matching.ANONYMOUS_CLASSES, true, false),
                arguments("enum with constant bodies, compiled for Java >= 17 (sealed)",
                        imported(EnumWithConstantBodies.class), Matching.ANONYMOUS_CLASSES, true, true),
                arguments("enum with constant bodies, compiled for Java >= 17 (sealed), not matching",
                        imported(EnumWithConstantBodies.class), Matching.RECORDS, false, false),
                arguments("enum with some constant bodies, compiled for Java >= 17 (sealed)",
                        imported(EnumWithSomeConstantBodies.class), Matching.ANONYMOUS_CLASSES, true, true),
                arguments("enum with constant bodies, compiled for Java < 17 (neither sealed nor final)",
                        (Supplier<JavaClasses>) SealedHierarchies::importEnumWithConstantBodiesCompiledForJava8, Matching.ANONYMOUS_CLASSES, false, false),
                arguments("non-sealed class",
                        imported(NonSealedSubclass.class), Matching.RECORDS, false, false),
                arguments("regular class",
                        imported(RegularClass.class), Matching.RECORDS, false, false),
                arguments("regular interface with an imported matching subclass",
                        imported(RegularInterface.class, RecordImplementingRegularInterface.class), Matching.RECORDS, false, false),
                // current behavior, see ClassFileImporterSealedTest.empty_permitted_subclasses_are_currently_not_recognized_by_ArchUnit():
                // if ArchUnit recognized this class as sealed with empty permitted subclasses, "only" should pass and "any" should fail.
                arguments("sealed class with empty permitted subclasses (only possible via bytecode manipulation)",
                        (Supplier<JavaClasses>) SealedHierarchies::importSealedClassWithEmptyPermittedSubclasses, Matching.RECORDS, false, false)
        );
    }

    @ParameterizedTest(name = "{0}: only passes = {3}, any passes = {4}")
    @MethodSource("permitted_subclasses_matrix")
    void only_permit_subclasses_that(String kind, Supplier<JavaClasses> classes, Matching matching, boolean onlyPasses, boolean ignoredAnyPasses) {
        List<ArchRule> rules = List.of(
                matching.fluent.apply(classes().should().onlyPermitSubclassesThat()),
                classes().should().onlyPermitSubclassesThat(matching.predicate),
                classes().should(ArchConditions.onlyPermitSubclassesThat(matching.predicate)));

        for (ArchRule rule : rules) {
            assertThat(rule.evaluate(classes.get()).hasViolation())
                    .as("'%s' violated for %s", rule.getDescription(), kind)
                    .isEqualTo(!onlyPasses);
        }
    }

    @ParameterizedTest(name = "{0}: only passes = {3}, any passes = {4}")
    @MethodSource("permitted_subclasses_matrix")
    void permit_any_subclass_that(String kind, Supplier<JavaClasses> classes, Matching matching, boolean ignoredOnlyPasses, boolean anyPasses) {
        List<ArchRule> rules = List.of(
                matching.fluent.apply(classes().should().permitAnySubclassThat()),
                classes().should().permitAnySubclassThat(matching.predicate),
                classes().should(ArchConditions.permitAnySubclassThat(matching.predicate)));

        for (ArchRule rule : rules) {
            assertThat(rule.evaluate(classes.get()).hasViolation())
                    .as("'%s' violated for %s", rule.getDescription(), kind)
                    .isEqualTo(!anyPasses);
        }
    }

    @Test
    void only_permit_subclasses_that_reports_each_permitted_subclass_not_matching() {
        EvaluationResult result = classes().should().onlyPermitSubclassesThat().areRecords()
                .evaluate(importClasses(SealedPermittingRecordAndNonRecord.class, SealedPermittingNoRecord.class));

        assertThat(result.getFailureReport().getDetails()).containsExactlyInAnyOrder(
                permitsSubclassMessage(SealedPermittingRecordAndNonRecord.class, NonSealedSubclass.class),
                permitsSubclassMessage(SealedPermittingNoRecord.class, FinalSubclass.class),
                permitsSubclassMessage(SealedPermittingNoRecord.class, SealedSubclass.class));
        assertThat(result.getFailureReport().toString()).contains("classes should only permit subclasses that are records");
    }

    @Test
    void only_permit_subclasses_that_reports_classes_that_are_neither_sealed_nor_final() {
        EvaluationResult result = classes().should().onlyPermitSubclassesThat().areRecords()
                .evaluate(importClasses(RegularClass.class, FinalClass.class));

        assertThat(singleLineFailureReportOf(result))
                .containsPattern(String.format("Class <%s> is neither sealed nor final in %s",
                        quote(RegularClass.class.getName()), LOCATION_PATTERN))
                .doesNotContain(FinalClass.class.getName());
    }

    @Test
    void permit_any_subclass_that_reports_permitted_subclasses_if_none_matches() {
        EvaluationResult result = classes().should().permitAnySubclassThat().areRecords()
                .evaluate(importClasses(SealedPermittingNoRecord.class, SealedPermittingRecordAndNonRecord.class, FinalClass.class));

        assertThat(singleLineFailureReportOf(result))
                .contains("classes should permit any subclass that are records")
                .contains(permitsSubclassMessage(SealedPermittingNoRecord.class, FinalSubclass.class))
                .contains(permitsSubclassMessage(SealedPermittingNoRecord.class, SealedSubclass.class))
                .containsPattern(String.format("Class <%s> permits no subclasses in %s",
                        quote(FinalClass.class.getName()), LOCATION_PATTERN))
                .doesNotContain(SealedPermittingRecordAndNonRecord.class.getName());
    }

    static Stream<Arguments> no_classes_should_negates_permitted_subclasses_conditions() {
        return Stream.of(
                // rule, class violating the negated rule, class satisfying the negated rule
                arguments(noClasses().should().onlyPermitSubclassesThat().areRecords(), SealedPermittingOnlyRecords.class, SealedPermittingRecordAndNonRecord.class),
                arguments(noClasses().should().onlyPermitSubclassesThat().areRecords(), FinalClass.class, RegularClass.class),
                arguments(noClasses().should().permitAnySubclassThat().areRecords(), SealedPermittingRecordAndNonRecord.class, SealedPermittingNoRecord.class),
                arguments(noClasses().should().permitAnySubclassThat().areRecords(), SealedPermittingOnlyRecords.class, FinalClass.class));
    }

    @ParameterizedTest
    @MethodSource
    void no_classes_should_negates_permitted_subclasses_conditions(ArchRule rule, Class<?> violating, Class<?> satisfying) {
        EvaluationResult result = rule.evaluate(importClasses(violating, satisfying));

        assertThat(singleLineFailureReportOf(result))
                .contains(violating.getName())
                .doesNotContain(satisfying.getName());
    }

    private static String permitsSubclassMessage(Class<?> sealedClass, Class<?> permittedSubclass) {
        return String.format("Class <%s> permits subclass <%s> in %s", sealedClass.getName(), permittedSubclass.getName(), "(SealedHierarchies.java:0)");
    }

    private static Supplier<JavaClasses> imported(Class<?>... classes) {
        return () -> new ClassFileImporter().importClasses(classes);
    }

    private enum Matching {
        RECORDS(ClassesThat::areRecords, are(JavaClass.Predicates.RECORDS)),
        ANONYMOUS_CLASSES(ClassesThat::areAnonymousClasses, are(JavaClass.Predicates.ANONYMOUS_CLASSES)),
        TRANSITIVELY_PERMITTED_SUBCLASS(that -> that.haveSimpleName("TransitivelyPermittedSubclass"),
                simpleName("TransitivelyPermittedSubclass"));

        private final Function<ClassesThat<ClassesShouldConjunction>, ClassesShouldConjunction> fluent;
        private final DescribedPredicate<JavaClass> predicate;

        Matching(Function<ClassesThat<ClassesShouldConjunction>, ClassesShouldConjunction> fluent, DescribedPredicate<JavaClass> predicate) {
            this.fluent = fluent;
            this.predicate = predicate;
        }
    }
}
