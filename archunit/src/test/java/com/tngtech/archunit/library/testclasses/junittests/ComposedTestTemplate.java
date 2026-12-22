package com.tngtech.archunit.library.testclasses.junittests;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;

/** A custom annotation composed from JUnit Jupiter's {@code @TestTemplate}, like JUnit Pioneer's {@code @RetryingTest}. */
@Retention(RetentionPolicy.RUNTIME)
@org.junit.jupiter.api.TestTemplate
public @interface ComposedTestTemplate {
}
