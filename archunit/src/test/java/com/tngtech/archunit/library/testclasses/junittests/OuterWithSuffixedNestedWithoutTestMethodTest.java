package com.tngtech.archunit.library.testclasses.junittests;

import org.junit.jupiter.api.Nested;

public class OuterWithSuffixedNestedWithoutTestMethodTest {
    @org.junit.jupiter.api.Test
    public void works() {
    }

    @Nested
    public class InnerWithoutTestMethodTest {
        public void helper() {
        }
    }
}
