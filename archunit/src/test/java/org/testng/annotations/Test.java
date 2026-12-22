package org.testng.annotations;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;

/** Minimal stand-in for TestNG's annotation, so tests can use it without a TestNG dependency. */
@Retention(RetentionPolicy.RUNTIME)
public @interface Test {
}
