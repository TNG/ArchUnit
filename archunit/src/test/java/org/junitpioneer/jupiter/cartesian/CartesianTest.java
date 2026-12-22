package org.junitpioneer.jupiter.cartesian;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;

/** Minimal stand-in for JUnit Pioneer's annotation, so tests can use it without a junit-pioneer dependency. */
@Retention(RetentionPolicy.RUNTIME)
public @interface CartesianTest {
}
