package com.tngtech.archunit.lang.syntax.elements;

import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.lang.syntax.elements.testobjects.SealedHierarchies.AccessTarget;
import com.tngtech.archunit.lang.syntax.elements.testobjects.SealedHierarchies.RegularClassAccessingSealedClass;
import com.tngtech.archunit.lang.syntax.elements.testobjects.SealedHierarchies.RegularClassAccessingTarget;
import com.tngtech.archunit.lang.syntax.elements.testobjects.SealedHierarchies.SealedAccessingTarget;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import static com.tngtech.archunit.testutil.Assertions.assertThatRule;
import static java.util.regex.Pattern.quote;

public class ShouldClassesThatSealedTest {

    @ParameterizedTest
    @MethodSource("com.tngtech.archunit.lang.syntax.elements.ShouldClassesThatTest#no_classes_should_that_rule_starts")
    void areSealed_predicate(ClassesThat<ClassesShouldConjunction> noClassesShouldThatRuleStart) {
        assertThatRule(noClassesShouldThatRuleStart.areSealed())
                .checking(new ClassFileImporter().importClasses(
                        RegularClassAccessingSealedClass.class, SealedAccessingTarget.class, RegularClassAccessingTarget.class, AccessTarget.class))
                .hasViolationMatching(".*" + quote(RegularClassAccessingSealedClass.class.getName()) + ".* calls constructor .*" + quote(SealedAccessingTarget.class.getName()) + ".*")
                .hasNoViolationMatching(".*" + quote(RegularClassAccessingTarget.class.getName()) + ".*" + quote(AccessTarget.class.getName()) + ".*");
    }

    @ParameterizedTest
    @MethodSource("com.tngtech.archunit.lang.syntax.elements.ShouldClassesThatTest#no_classes_should_that_rule_starts")
    void areNotSealed_predicate(ClassesThat<ClassesShouldConjunction> noClassesShouldThatRuleStart) {
        assertThatRule(noClassesShouldThatRuleStart.areNotSealed())
                .checking(new ClassFileImporter().importClasses(
                        RegularClassAccessingSealedClass.class, SealedAccessingTarget.class, RegularClassAccessingTarget.class, AccessTarget.class))
                .hasViolationMatching(".*" + quote(RegularClassAccessingTarget.class.getName()) + ".* calls constructor .*" + quote(AccessTarget.class.getName()) + ".*")
                .hasNoViolationMatching(".*" + quote(RegularClassAccessingSealedClass.class.getName()) + ".*" + quote(SealedAccessingTarget.class.getName()) + ".*");
    }
}
