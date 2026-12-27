package com.tngtech.archunit.library.testclasses.junittests;

import org.junit.jupiter.api.Nested;

public class DeeplyNestedOnlyTest {
    @Nested
    public class Level1 {
        @Nested
        public class Level2 {
            @org.junit.jupiter.api.Test
            public void works() {
            }
        }
    }
}
