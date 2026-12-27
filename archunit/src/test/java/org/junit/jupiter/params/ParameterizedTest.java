package org.junit.jupiter.params;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;

/** Minimal stand-in for JUnit Jupiter's annotation, so tests can use it without a junit-jupiter-params dependency. */
@Retention(RetentionPolicy.RUNTIME)
public @interface ParameterizedTest {
}
