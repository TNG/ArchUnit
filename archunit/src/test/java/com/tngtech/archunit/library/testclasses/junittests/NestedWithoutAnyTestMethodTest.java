package com.tngtech.archunit.library.testclasses.junittests;

import org.junit.jupiter.api.Nested;

public class NestedWithoutAnyTestMethodTest {
    @Nested
    public class Level1 {
        public void helper() {
        }
    }
}
