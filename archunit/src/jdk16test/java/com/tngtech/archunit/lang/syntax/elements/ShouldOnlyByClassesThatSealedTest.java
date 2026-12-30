package com.tngtech.archunit.lang.syntax.elements;

import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.lang.syntax.elements.testobjects.SealedHierarchies.AccessTarget;
import com.tngtech.archunit.lang.syntax.elements.testobjects.SealedHierarchies.RegularClassAccessingTarget;
import com.tngtech.archunit.lang.syntax.elements.testobjects.SealedHierarchies.SealedAccessingTarget;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import static com.tngtech.archunit.testutil.Assertions.assertThatRule;
import static java.util.regex.Pattern.quote;

public class ShouldOnlyByClassesThatSealedTest {

    @ParameterizedTest
    @MethodSource("com.tngtech.archunit.lang.syntax.elements.ShouldOnlyByClassesThatTest#should_only_be_by_rule_starts")
    void areSealed_predicate(ClassesThat<ClassesShouldConjunction> classesShouldOnlyBeBy) {
        assertThatRule(classesShouldOnlyBeBy.areSealed())
                .checking(new ClassFileImporter().importClasses(SealedAccessingTarget.class, RegularClassAccessingTarget.class, AccessTarget.class))
                .hasViolationMatching(".*" + quote(RegularClassAccessingTarget.class.getName()) + ".* calls constructor .*" + quote(AccessTarget.class.getName()) + ".*")
                .hasNoViolationMatching(".*" + quote(SealedAccessingTarget.class.getName()) + ".*" + quote(AccessTarget.class.getName()) + ".*");
    }

    @ParameterizedTest
    @MethodSource("com.tngtech.archunit.lang.syntax.elements.ShouldOnlyByClassesThatTest#should_only_be_by_rule_starts")
    void areNotSealed_predicate(ClassesThat<ClassesShouldConjunction> classesShouldOnlyBeBy) {
        assertThatRule(classesShouldOnlyBeBy.areNotSealed())
                .checking(new ClassFileImporter().importClasses(SealedAccessingTarget.class, RegularClassAccessingTarget.class, AccessTarget.class))
                .hasViolationMatching(".*" + quote(SealedAccessingTarget.class.getName()) + ".* calls constructor .*" + quote(AccessTarget.class.getName()) + ".*")
                .hasNoViolationMatching(".*" + quote(RegularClassAccessingTarget.class.getName()) + ".*" + quote(AccessTarget.class.getName()) + ".*");
    }
}
