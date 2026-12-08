package com.tngtech.archunit.library.testclasses.junittests;

import org.junit.jupiter.api.Nested;

public class NestedOnlyTest {
    @Nested
    public class WhenEmpty {
        @org.junit.jupiter.api.Test
        public void works() {
        }
    }
}
