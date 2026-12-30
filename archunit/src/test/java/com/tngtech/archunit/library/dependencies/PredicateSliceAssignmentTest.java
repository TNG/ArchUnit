package com.tngtech.archunit.library.dependencies;

import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.lang.EvaluationResult;
import com.tngtech.archunit.library.testclasses.first.any.pkg.FirstAnyPkgClass;
import com.tngtech.archunit.library.testclasses.second.three.any.SecondThreeAnyClass;
import org.junit.Test;

import static com.tngtech.archunit.base.DescribedPredicate.alwaysTrue;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.simpleName;
import static com.tngtech.archunit.core.domain.TestUtils.importClassesWithContext;
import static com.tngtech.archunit.library.dependencies.PredicateSliceAssignment.slice;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class PredicateSliceAssignmentTest {

    @Test
    public void assigns_classes_to_slices_by_predicate() {
        JavaClasses classes = importClassesWithContext(Object.class, String.class, List.class, Set.class, Pattern.class);

        Slices slices = Slices.assignedFrom(
                slice("Lang", resideInAPackage("java.lang"))
                        .andSlice("Util", resideInAPackage("java.util..")))
                .transform(classes);

        assertThat(slices).extractingResultOf("getDescription").containsOnly("Slice Lang", "Slice Util");
        assertThat(sliceNamed(slices, "Slice Lang")).contains(classes.get(Object.class), classes.get(String.class));
        assertThat(sliceNamed(slices, "Slice Util")).contains(classes.get(List.class), classes.get(Set.class), classes.get(Pattern.class));
    }

    @Test
    public void ignores_classes_that_match_no_predicate() {
        JavaClasses classes = importClassesWithContext(Object.class, List.class);

        Slices slices = Slices.assignedFrom(slice("Lang", resideInAPackage("java.lang"))).transform(classes);

        assertThat(slices).hasSize(1);
        assertThat(sliceNamed(slices, "Slice Lang")).contains(classes.get(Object.class)).doesNotContain(classes.get(List.class));
    }

    @Test
    public void assigns_class_matching_several_predicates_to_first_matching_slice() {
        JavaClasses classes = importClassesWithContext(Object.class, String.class);

        Slices slices = Slices.assignedFrom(
                slice("Object", simpleName("Object"))
                        .andSlice("Everything", alwaysTrue()))
                .transform(classes);

        assertThat(sliceNamed(slices, "Slice Object")).containsOnly(classes.get(Object.class));
        assertThat(sliceNamed(slices, "Slice Everything")).contains(classes.get(String.class)).doesNotContain(classes.get(Object.class));
    }

    @Test
    public void slice_name_can_be_referenced_when_naming_slices() {
        JavaClasses classes = importClassesWithContext(Object.class);

        Slices slices = Slices.assignedFrom(slice("Lang", resideInAPackage("java.lang")))
                .namingSlices("Module $1")
                .transform(classes);

        assertThat(slices).extractingResultOf("getDescription").containsOnly("Module Lang");
    }

    @Test
    public void description_lists_slices_with_predicates() {
        PredicateSliceAssignment assignment = slice("Lang", resideInAPackage("java.lang"))
                .andSlice("Util", DescribedPredicate.<JavaClass>alwaysTrue().as("anything"));

        assertThat(assignment.getDescription())
                .isEqualTo("'Lang' defined by reside in a package 'java.lang', 'Util' defined by anything");
        assertThat(slices().assignedFrom(assignment).should().notDependOnEachOther().getDescription())
                .isEqualTo("slices assigned from 'Lang' defined by reside in a package 'java.lang', 'Util' defined by anything "
                        + "should not depend on each other");
    }

    @Test
    public void adding_a_slice_does_not_modify_the_original_assignment() {
        PredicateSliceAssignment original = slice("Lang", resideInAPackage("java.lang"));

        original.andSlice("Util", resideInAPackage("java.util.."));

        assertThat(original.getDescription()).isEqualTo("'Lang' defined by reside in a package 'java.lang'");
    }

    @Test
    public void rejects_duplicate_slice_names() {
        assertThatThrownBy(() -> slice("Lang", resideInAPackage("java.lang")).andSlice("Lang", resideInAPackage("java.util")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("'Lang' is already defined");
    }

    @Test
    public void rejects_empty_slice_names() {
        assertThatThrownBy(() -> slice(" ", resideInAPackage("java.lang")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("must not be empty");
    }

    @Test
    public void slices_defined_by_predicates_can_be_checked_by_rules() {
        JavaClasses classes = new ClassFileImporter().importClasses(FirstAnyPkgClass.class, SecondThreeAnyClass.class);

        EvaluationResult result = slices()
                .assignedFrom(slice("First", resideInAPackage("..testclasses.first.."))
                        .andSlice("Second", resideInAPackage("..testclasses.second..")))
                .should().notDependOnEachOther()
                .evaluate(classes);

        assertThat(result.hasViolation()).as("result has violation").isTrue();
        assertThat(result.getFailureReport().getDetails())
                .anySatisfy(detail -> assertThat(detail).contains("Slice First depends on Slice Second"));
    }

    private static Slice sliceNamed(Slices slices, String description) {
        return slices.stream()
                .filter(slice -> slice.getDescription().equals(description))
                .findFirst()
                .orElseThrow(() -> new AssertionError("No slice with description " + description));
    }
}
