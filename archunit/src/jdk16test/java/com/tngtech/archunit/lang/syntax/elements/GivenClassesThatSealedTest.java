package com.tngtech.archunit.lang.syntax.elements;

import java.util.List;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.lang.syntax.elements.testobjects.SealedHierarchies.FinalClass;
import com.tngtech.archunit.lang.syntax.elements.testobjects.SealedHierarchies.RegularClass;
import com.tngtech.archunit.lang.syntax.elements.testobjects.SealedHierarchies.SealedPermittingNoRecord;
import com.tngtech.archunit.lang.syntax.elements.testobjects.SealedHierarchies.SealedPermittingOnlyRecords;
import org.junit.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.elements.GivenClassesThatTest.filterResultOf;
import static com.tngtech.archunit.testutil.Assertions.assertThatTypes;

public class GivenClassesThatSealedTest {

    @Test
    public void areSealed_predicate() {
        List<JavaClass> classes = filterResultOf(classes().that().areSealed())
                .on(SealedPermittingOnlyRecords.class, SealedPermittingNoRecord.class, RegularClass.class, FinalClass.class);

        assertThatTypes(classes).matchInAnyOrder(SealedPermittingOnlyRecords.class, SealedPermittingNoRecord.class);
    }

    @Test
    public void areNotSealed_predicate() {
        List<JavaClass> classes = filterResultOf(classes().that().areNotSealed())
                .on(SealedPermittingOnlyRecords.class, SealedPermittingNoRecord.class, RegularClass.class, FinalClass.class);

        assertThatTypes(classes).matchInAnyOrder(RegularClass.class, FinalClass.class);
    }
}
