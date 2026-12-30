package com.tngtech.archunit.lang.syntax.elements;

import java.util.List;

import com.tngtech.archunit.core.domain.JavaMember;
import com.tngtech.archunit.lang.syntax.elements.testobjects.SealedHierarchies.FinalClass;
import com.tngtech.archunit.lang.syntax.elements.testobjects.SealedHierarchies.RegularClass;
import com.tngtech.archunit.lang.syntax.elements.testobjects.SealedHierarchies.SealedPermittingNoRecord;
import org.junit.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.members;
import static com.tngtech.archunit.lang.syntax.elements.GivenMembersDeclaredInClassesThatTest.filterResultOf;
import static com.tngtech.archunit.testutil.Assertions.assertThatMembers;

public class GivenMembersDeclaredInClassesThatSealedTest {

    @Test
    public void areSealed_predicate() {
        List<JavaMember> members = filterResultOf(members().that().areDeclaredInClassesThat().areSealed())
                .on(SealedPermittingNoRecord.class, RegularClass.class, FinalClass.class);

        assertThatMembers(members).matchInAnyOrderMembersOf(SealedPermittingNoRecord.class);
    }

    @Test
    public void areNotSealed_predicate() {
        List<JavaMember> members = filterResultOf(members().that().areDeclaredInClassesThat().areNotSealed())
                .on(SealedPermittingNoRecord.class, RegularClass.class, FinalClass.class);

        assertThatMembers(members).matchInAnyOrderMembersOf(RegularClass.class, FinalClass.class);
    }
}
