/*
 * Copyright 2014-2026 TNG Technology Consulting GmbH
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.tngtech.archunit.library;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.tngtech.archunit.PublicAPI;
import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.AccessTarget.FieldAccessTarget;
import com.tngtech.archunit.core.domain.JavaAccess;
import com.tngtech.archunit.core.domain.JavaAccess.Functions.Get;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaField;
import com.tngtech.archunit.core.domain.JavaFieldAccess;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.conditions.ArchConditions;

import static com.tngtech.archunit.PublicAPI.Usage.ACCESS;
import static com.tngtech.archunit.base.DescribedPredicate.not;
import static com.tngtech.archunit.core.domain.AccessTarget.Predicates.constructor;
import static com.tngtech.archunit.core.domain.AccessTarget.Predicates.declaredIn;
import static com.tngtech.archunit.core.domain.JavaAccess.Predicates.originOwner;
import static com.tngtech.archunit.core.domain.JavaCall.Predicates.target;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.assignableTo;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage;
import static com.tngtech.archunit.core.domain.properties.CanBeAnnotated.Predicates.annotatedWith;
import static com.tngtech.archunit.core.domain.properties.HasName.Predicates.name;
import static com.tngtech.archunit.core.domain.properties.HasOwner.Predicates.With.owner;
import static com.tngtech.archunit.core.domain.properties.HasParameterTypes.Predicates.rawParameterTypes;
import static com.tngtech.archunit.core.domain.properties.HasType.Functions.GET_RAW_TYPE;
import static com.tngtech.archunit.lang.ConditionEvent.createMessage;
import static com.tngtech.archunit.lang.SimpleConditionEvent.violated;
import static com.tngtech.archunit.lang.conditions.ArchConditions.accessField;
import static com.tngtech.archunit.lang.conditions.ArchConditions.accessTargetWhere;
import static com.tngtech.archunit.lang.conditions.ArchConditions.beAnnotatedWith;
import static com.tngtech.archunit.lang.conditions.ArchConditions.callCodeUnitWhere;
import static com.tngtech.archunit.lang.conditions.ArchConditions.callMethodWhere;
import static com.tngtech.archunit.lang.conditions.ArchConditions.dependOnClassesThat;
import static com.tngtech.archunit.lang.conditions.ArchConditions.setFieldWhere;
import static com.tngtech.archunit.lang.conditions.ArchPredicates.is;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noFields;
import static java.util.Collections.emptyList;
import static java.util.stream.Collectors.groupingBy;

/**
 * GeneralCodingRules provides a set of very general {@link ArchCondition ArchConditions}
 * and {@link ArchRule ArchRules} for coding that might be useful in various projects.
 *
 * <p>
 * When checking these rules, it is always important to remember that all necessary classes need to be
 * imported. E.g. if {@link #ACCESS_STANDARD_STREAMS} is checked, which looks for calls on classes
 * assignable to {@link Throwable}, it is important to ensure that {@link Exception} and {@link RuntimeException}
 * are imported as well, otherwise ArchUnit does not know about the inheritance structure of these exceptions,
 * and thus will not consider a call of {@link RuntimeException} a violation, since it does not know that
 * {@link RuntimeException} extends {@link Throwable}.
 * For further information refer to {@link ClassFileImporter}.
 * </p>
 */
@PublicAPI(usage = ACCESS)
public final class GeneralCodingRules {
    private GeneralCodingRules() {
    }

    /**
     * A condition that matches classes that access {@link System#out} or {@link System#err},
     * call methods of {@link java.lang.IO} (JDK 25+), or call {@link Throwable#printStackTrace()}.
     *
     * <p>
     * Example:
     * <pre>{@code
     * System.out.println("foo"); // matches
     * System.err.println("bar"); // matches
     *
     * OutputStream out = System.out; // matches
     * out.write(bytes);
     *
     * IO.println("foo"); // matches (JDK 25+)
     * IO.print("bar"); // matches (JDK 25+)
     * IO.readln(); // matches (JDK 25+)
     *
     * try {
     *     // ...
     * } catch (Exception e) {
     *     e.printStackTrace(); // matches
     * }
     * }</pre>
     * </p>
     *
     * <p>
     * For information about checking this condition, refer to {@link GeneralCodingRules}.
     * </p>
     *
     * @see #NO_CLASSES_SHOULD_ACCESS_STANDARD_STREAMS
     */
    @PublicAPI(usage = ACCESS)
    public static final ArchCondition<JavaClass> ACCESS_STANDARD_STREAMS = accessStandardStreams();

    private static ArchCondition<JavaClass> accessStandardStreams() {
        ArchCondition<JavaClass> accessToSystemOut = accessField(System.class, "out");
        ArchCondition<JavaClass> accessToSystemErr = accessField(System.class, "err");
        ArchCondition<JavaClass> callOfPrintStackTrace = callMethodWhere(
                target(name("printStackTrace"))
                        .and(target(owner(assignableTo(Throwable.class))))
                        .and(target(rawParameterTypes(new Class[0]))));
        // Referenced by name so ArchUnit remains loadable on JDKs that do not yet provide java.lang.IO
        ArchCondition<JavaClass> callOfJavaLangIO = callMethodWhere(target(declaredIn("java.lang.IO")));

        return accessToSystemOut.or(accessToSystemErr).or(callOfPrintStackTrace).or(callOfJavaLangIO)
                .as("access standard streams");
    }

    /**
     * A rule that checks that none of the given classes access the standard streams
     * {@link System#out} and {@link System#err}, call methods of {@link java.lang.IO} (JDK 25+),
     * or call {@link Throwable#printStackTrace()}.
     *
     * <p>
     * It is generally good practice to use correct logging instead of writing to the console.
     * <ul>
     * <li>Writing to the console cannot be configured in production</li>
     * <li>Writing to the console is synchronized and can lead to bottle necks</li>
     * </ul>
     * </p>
     *
     * <p>
     * Example:
     * <pre>{@code
     * System.out.println("foo"); // violation
     * System.err.println("bar"); // violation
     *
     * OutputStream out = System.out; // violation
     * out.write(bytes);
     *
     * IO.println("foo"); // violation (JDK 25+)
     * IO.print("bar"); // violation (JDK 25+)
     * IO.readln(); // violation (JDK 25+)
     *
     * try {
     *     // ...
     * } catch (Exception e) {
     *     e.printStackTrace(); // violation
     * }
     * }</pre>
     * </p>
     *
     * <p>
     * For information about checking this rule, refer to {@link GeneralCodingRules}.
     * </p>
     *
     * @see #ACCESS_STANDARD_STREAMS
     */
    @PublicAPI(usage = ACCESS)
    public static final ArchRule NO_CLASSES_SHOULD_ACCESS_STANDARD_STREAMS =
            noClasses().should(ACCESS_STANDARD_STREAMS);

    /**
     * A condition that matches classes that throw generic exceptions like
     * {@code Exception}, {@code RuntimeException}, or {@code Throwable}.
     * More precisely, the condition matches when a constructor of the
     * mentioned classes is called.
     *
     * <p>
     * Example:
     * <pre>{@code
     * throw new Exception(); // matches
     * throw new RuntimeException("error"); // matches
     * throw new Throwable("error"); // matches
     *
     * class CustomException extends Throwable { // matches
     * }
     *
     * class CustomException extends Exception {
     *     CustomException() {
     *         super("error"); // does not match
     *     }
     * }
     * }</pre>
     * </p>
     *
     * <p>
     * For information about checking this condition, refer to {@link GeneralCodingRules}.
     * </p>
     *
     * @see #NO_CLASSES_SHOULD_THROW_GENERIC_EXCEPTIONS
     */
    @PublicAPI(usage = ACCESS)
    public static final ArchCondition<JavaClass> THROW_GENERIC_EXCEPTIONS = throwGenericExceptions();

    private static ArchCondition<JavaClass> throwGenericExceptions() {
        ArchCondition<JavaClass> creationOfThrowable =
                callCodeUnitWhere(target(is(constructor()).and(is(declaredIn(Throwable.class)))));
        ArchCondition<JavaClass> creationOfException =
                callCodeUnitWhere(target(is(constructor()).and(is(declaredIn(Exception.class))))
                        .and(not(originOwner(is(assignableTo(Exception.class))))));
        ArchCondition<JavaClass> creationOfRuntimeException =
                callCodeUnitWhere(target(is(constructor()).and(is(declaredIn(RuntimeException.class))))
                        .and(not(originOwner(is(assignableTo(RuntimeException.class))))));

        return creationOfThrowable.or(creationOfException).or(creationOfRuntimeException).as("throw generic exceptions");
    }

    /**
     * A rule that checks that none of the given classes throw generic exceptions like
     * {@code Exception}, {@code RuntimeException}, or {@code Throwable}.
     * More precisely, the rule reports a violation when a constructor of the
     * mentioned classes is called.
     *
     * <p>
     * It is generally good practice to throw specific exceptions like {@link java.lang.IllegalArgumentException}
     * or custom exceptions, instead of throwing generic exceptions like {@link java.lang.RuntimeException}.
     * </p>
     *
     * <p>
     * Example:
     * <pre>{@code
     * throw new Exception(); // violation
     * throw new RuntimeException("error"); // violation
     * throw new Throwable("error"); // violation
     *
     * class CustomException extends Throwable { // violation
     * }
     *
     * class CustomException extends Exception {
     *     CustomException() {
     *         super("error"); // no violation
     *     }
     * }
     * }</pre>
     * </p>
     *
     * <p>
     * For information about checking this rule, refer to {@link GeneralCodingRules}.
     * </p>
     *
     * @see #THROW_GENERIC_EXCEPTIONS
     */
    @PublicAPI(usage = ACCESS)
    public static final ArchRule NO_CLASSES_SHOULD_THROW_GENERIC_EXCEPTIONS =
            noClasses().should(THROW_GENERIC_EXCEPTIONS);

    /**
     * A condition that matches classes that access Java Util Logging.
     *
     * <p>
     * Example:
     * <pre>{@code
     * import java.util.logging.Logger;
     *
     * Logger logger = Logger.getLogger("Example"); // matches
     * }</pre>
     * </p>
     *
     * <p>
     * For information about checking this condition, refer to {@link GeneralCodingRules}.
     * </p>
     *
     * @see #NO_CLASSES_SHOULD_USE_JAVA_UTIL_LOGGING
     */
    @PublicAPI(usage = ACCESS)
    public static final ArchCondition<JavaClass> USE_JAVA_UTIL_LOGGING =
            setFieldWhere(resideInAPackage("java.util.logging..")
                    .onResultOf(Get.<JavaFieldAccess, FieldAccessTarget>target().then(GET_RAW_TYPE)))
                    .as("use java.util.logging");

    /**
     * A rule that checks that none of the given classes access Java Util Logging.
     *
     * <p>
     * Most projects use the more powerful LOG4J or Logback instead of java.util.logging, often hidden behind
     * SLF4J. In this case it's important to ensure consistent use of the agreed logging framework.
     * </p>
     *
     * <p>
     * Example:
     * <pre>{@code
     * import java.util.logging.Logger;
     *
     * Logger logger = Logger.getLogger("Example"); // violation
     * }</pre>
     * </p>
     *
     * <p>
     * For information about checking this rule, refer to {@link GeneralCodingRules}.
     * </p>
     *
     * @see #USE_JAVA_UTIL_LOGGING
     */
    @PublicAPI(usage = ACCESS)
    public static final ArchRule NO_CLASSES_SHOULD_USE_JAVA_UTIL_LOGGING =
            noClasses().should(USE_JAVA_UTIL_LOGGING);

    /**
     * A condition that matches classes that access JodaTime.
     *
     * <p>
     * Example:
     * <pre>{@code
     * import org.joda.time.DateTime;
     *
     * DateTime now = DateTime.now(); // matches
     * }</pre>
     * </p>
     *
     * <p>
     * For information about checking this condition, refer to {@link GeneralCodingRules}.
     * </p>
     *
     * @see #NO_CLASSES_SHOULD_USE_JODATIME
     */
    @PublicAPI(usage = ACCESS)
    public static final ArchCondition<JavaClass> USE_JODATIME =
            dependOnClassesThat(resideInAPackage("org.joda.time"))
                    .as("use JodaTime");

    /**
     * A rule that checks that none of the given classes access JodaTime.
     *
     * <p>
     * Modern Java projects use the [java.time] API instead of the JodaTime library.
     * </p>
     *
     * <p>
     * Example:
     * <pre>{@code
     * import org.joda.time.DateTime;
     *
     * DateTime now = DateTime.now(); // violation
     * }</pre>
     * </p>
     *
     * <p>
     * For information about checking this rule, refer to {@link GeneralCodingRules}.
     * </p>
     *
     * @see #USE_JODATIME
     */
    @PublicAPI(usage = ACCESS)
    public static final ArchRule NO_CLASSES_SHOULD_USE_JODATIME =
            noClasses().should(USE_JODATIME).because("modern Java projects use the [java.time] API instead");

    /**
     * A condition that matches fields that have an annotation for injection.
     *
     * <p>
     * Example:
     * <pre>{@code
     * class Example {
     *
     *     @Resource
     *     DataSource dataSource; // matches
     *
     *     @Inject
     *     File configFile; // matches
     *
     *     @Autowired
     *     CustomerService customerService; // matches
     * }
     * }</pre>
     * </p>
     *
     * <p>
     * For information about checking this condition, refer to {@link GeneralCodingRules}.
     * </p>
     *
     * @see #NO_CLASSES_SHOULD_USE_FIELD_INJECTION
     */
    @PublicAPI(usage = ACCESS)
    public static final ArchCondition<JavaField> BE_ANNOTATED_WITH_AN_INJECTION_ANNOTATION =
            ArchConditions.<JavaField>beAnnotatedWith("org.springframework.beans.factory.annotation.Autowired")
                    .or(beAnnotatedWith("org.springframework.beans.factory.annotation.Value"))
                    .or(beAnnotatedWith("com.google.inject.Inject"))
                    .or(beAnnotatedWith("javax.inject.Inject"))
                    .or(beAnnotatedWith("javax.annotation.Resource"))
                    .or(beAnnotatedWith("jakarta.inject.Inject"))
                    .or(beAnnotatedWith("jakarta.annotation.Resource"))
                    .as("be annotated with an injection annotation");

    /**
     * A rule that checks that none of the given classes uses field injection.
     *
     * <p>
     * Field injection is seen as an anti-pattern.
     * It is a good practice to use constructor injection for mandatory dependencies and setter injection for optional dependencies.
     * </p>
     *
     * <p>
     * Example:
     * <pre>{@code
     * class Example {
     *
     *     @Resource
     *     DataSource dataSource; // violation
     *
     *     @Inject
     *     File configFile; // violation
     *
     *     @Autowired
     *     CustomerService customerService; // violation
     * }
     * }</pre>
     * </p>
     *
     * <p>
     * For information about checking this rule, refer to {@link GeneralCodingRules}.
     * </p>
     *
     * @see #BE_ANNOTATED_WITH_AN_INJECTION_ANNOTATION
     */
    @PublicAPI(usage = ACCESS)
    public static final ArchRule NO_CLASSES_SHOULD_USE_FIELD_INJECTION =
            noFields().should(BE_ANNOTATED_WITH_AN_INJECTION_ANNOTATION)
                    .as("no classes should use field injection")
                    .because("field injection is considered harmful; use constructor injection or setter injection instead; "
                            + "see https://stackoverflow.com/q/39890849 for detailed explanations");

    /**
     * A rule that checks that every test class has the same package as the implementation class.<br>
     * The rule assumes that tests can be identified by having the same name as the implementation class,
     * but suffixed with "Test" (e.g. {@code SomeClass} -> {@code SomeClassTest}).<br>
     * To customize the name suffix that identifies test classes please refer to
     * {@link #testClassesShouldResideInTheSamePackageAsImplementation(String)}
     */
    @PublicAPI(usage = ACCESS)
    public static ArchRule testClassesShouldResideInTheSamePackageAsImplementation() {
        return testClassesShouldResideInTheSamePackageAsImplementation("Test");
    }

    /**
     * A rule that checks that every test class resides in the same package as the implementation class.<br>
     * This rule will identify "test classes" solely by class name convention. I.e. for a given
     * class {@code SomeObject} the respective test class will be derived as {@code SomeObject${testClassSuffix}}
     * taking into account the supplied {@code testClassSuffix}. If the {@code testClassSuffix}
     * would for example be {@code "Tests"}, then {@code SomeObjectTests} would be identified as the associated test class
     * of {@code SomeObject}.
     *
     * @param testClassSuffix The suffix that distinguishes test classes from their respective implementation class under test, e.g. {@code "Test"}
     * @see #testClassesShouldResideInTheSamePackageAsImplementation()
     */
    @PublicAPI(usage = ACCESS)
    public static ArchRule testClassesShouldResideInTheSamePackageAsImplementation(String testClassSuffix) {
        return classes().should(resideInTheSamePackageAsTheirTestClasses(testClassSuffix))
                .as("test classes should reside in the same package as their implementation classes");
    }

    private static ArchCondition<JavaClass> resideInTheSamePackageAsTheirTestClasses(String testClassSuffix) {
        return new ArchCondition<JavaClass>("reside in the same package as their test classes") {
            Map<String, List<JavaClass>> testClassesBySimpleClassName = new HashMap<>();
            Map<String, List<JavaClass>> classesByPackageName = new HashMap<>();

            @Override
            public void init(Collection<JavaClass> allClasses) {
                testClassesBySimpleClassName = allClasses.stream()
                        .filter(clazz -> clazz.getName().endsWith(testClassSuffix))
                        .collect(groupingBy(JavaClass::getSimpleName));

                classesByPackageName = allClasses.stream()
                        .collect(groupingBy(JavaClass::getPackageName));
            }

            @Override
            public void check(JavaClass implementationClass, ConditionEvents events) {
                String implementationClassName = implementationClass.getSimpleName();
                String implementationClassPackageName = implementationClass.getPackageName();
                String possibleTestClassName = implementationClassName + testClassSuffix;
                List<JavaClass> possibleTestClasses = testClassesBySimpleClassName.getOrDefault(possibleTestClassName, emptyList());

                boolean isTestClassInWrongPackage = !possibleTestClasses.isEmpty()
                        && possibleTestClasses.stream().noneMatch(clazz -> clazz.getPackageName().equals(implementationClassPackageName))
                        && !allPossibleTestClassesHaveImplementationInRightPackage(possibleTestClasses);

                if (isTestClassInWrongPackage) {
                    possibleTestClasses.forEach(wrongTestClass -> {
                        String message = createMessage(wrongTestClass,
                                String.format("does not reside in same package as implementation class <%s>", implementationClass.getName()));
                        events.add(violated(wrongTestClass, message));
                    });
                }
            }

            private boolean allPossibleTestClassesHaveImplementationInRightPackage(List<JavaClass> possibleTestClasses) {
                return possibleTestClasses.stream()
                        .allMatch(testClazz -> classesByPackageName.getOrDefault(testClazz.getPackageName(), emptyList())
                                .stream()
                                 .anyMatch(clazz -> testClazz.getSimpleName().equals(clazz.getSimpleName() + testClassSuffix)));
            }
        };
    }

    /**
     * A rule that checks that all {@link AssertionError AssertionErrors} (e.g. from the {@code assert} keyword) have a detail message.
     * <p>
     * Example:
     * <pre>{@code
     * assert x > 0;  // violation
     * throw new AssertionError();  // violation
     *
     * assert x > 0 : "x is not positive";  // no violation
     * throw new AssertionError("x is not positive");  // no violation
     * }</pre>
     * </p>
     */
    @PublicAPI(usage = ACCESS)
    public static final ArchRule ASSERTIONS_SHOULD_HAVE_DETAIL_MESSAGE =
            noClasses().should().callConstructor(AssertionError.class /* without detailMessage */)
                    .because("assertions should have a detail message");

    /**
     * A rule checking that no class accesses {@link Deprecated} members (i.e. calls methods or constructors, or accesses fields)
     * or in other ways depends on {@link Deprecated} classes.
     */
    @PublicAPI(usage = ACCESS)
    public static final ArchRule DEPRECATED_API_SHOULD_NOT_BE_USED =
            noClasses()
                    .should(accessTargetWhere(JavaAccess.Predicates.target(annotatedWith(Deprecated.class))).as("access @Deprecated members"))
                    .orShould(dependOnClassesThat(annotatedWith(Deprecated.class)).as("depend on @Deprecated classes"))
                    .because("there should be a better alternative");

    /**
     * A rule checking that no classes uses old date and time classes and point out to use the Java 8 time API.
     */
    @PublicAPI(usage = ACCESS)
    public static final ArchRule OLD_DATE_AND_TIME_CLASSES_SHOULD_NOT_BE_USED =
            noClasses()
                    .should().dependOnClassesThat().haveFullyQualifiedName("java.sql.Date")
                    .orShould().dependOnClassesThat().haveFullyQualifiedName("java.sql.Time")
                    .orShould().dependOnClassesThat().haveFullyQualifiedName("java.sql.Timestamp")
                    .orShould().dependOnClassesThat().haveFullyQualifiedName("java.util.Calendar")
                    .orShould().dependOnClassesThat().haveFullyQualifiedName("java.util.Date")
                    .as("java.time API should be used")
                    .because("legacy date/time APIs have been replaced since Java 8 (JSR 310)");

    private static final String[] JUNIT_TEST_ANNOTATIONS = {
            "org.junit.Test",
            "org.junit.jupiter.api.Test",
            "org.junit.jupiter.api.RepeatedTest",
            "org.junit.jupiter.params.ParameterizedTest",
            "org.junit.jupiter.api.TestFactory",
            "org.junit.jupiter.api.TestTemplate",
            "org.junitpioneer.jupiter.cartesian.CartesianTest",
            "org.junitpioneer.jupiter.RetryingTest",
            "org.testng.annotations.Test"
    };

    /**
     * A condition that matches classes that declare or inherit at least one JUnit test method
     * (i.e. a method annotated with {@code @Test}, {@code @ParameterizedTest}, {@code @RepeatedTest},
     * {@code @TestFactory}, {@code @TestTemplate}, JUnit Pioneer {@code @CartesianTest} or {@code @RetryingTest}, or TestNG {@code @Test}),
     * or that contain a nested class (e.g. JUnit 5 {@code @Nested}) with such a method.
     *
     * @see #TEST_CLASSES_SHOULD_HAVE_TEST_METHODS
     */
    @PublicAPI(usage = ACCESS)
    public static final ArchCondition<JavaClass> HAVE_TEST_METHODS =
            new ArchCondition<JavaClass>("have test methods") {
                @Override
                public void check(JavaClass javaClass, ConditionEvents events) {
                    boolean satisfied = hasTestMethod(javaClass) || hasNestedClassWithTestMethod(javaClass);
                    String message = createMessage(javaClass,
                            (satisfied ? "has" : "does not have") + " test methods");
                    events.add(new com.tngtech.archunit.lang.SimpleConditionEvent(javaClass, satisfied, message));
                }
            };

    private static boolean hasNestedClassWithTestMethod(JavaClass outer) {
        for (JavaClass candidate : outer.getPackage().getClasses()) {
            if (candidate.isNestedClass() && isEnclosedBy(candidate, outer) && hasTestMethod(candidate)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isEnclosedBy(JavaClass candidate, JavaClass outer) {
        java.util.Optional<JavaClass> enclosing = candidate.getEnclosingClass();
        while (enclosing.isPresent()) {
            if (enclosing.get().equals(outer)) {
                return true;
            }
            enclosing = enclosing.get().getEnclosingClass();
        }
        return false;
    }

    private static boolean hasTestMethod(JavaClass javaClass) {
        for (com.tngtech.archunit.core.domain.JavaMethod method : javaClass.getAllMethods()) {
            for (String annotation : JUNIT_TEST_ANNOTATIONS) {
                if (method.isAnnotatedWith(annotation) || method.isMetaAnnotatedWith(annotation)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * A rule that checks that every non-abstract class whose simple name ends with "Test"
     * has at least one test method.
     * The rule passes if there are no matching test classes at all.
     * Classes annotated with JUnit Jupiter's {@code @Disabled} or JUnit 4's {@code @Ignore} are ignored.
     * <p>
     * Example:
     * <pre>{@code
     * class OrderServiceTest {
     *     @Test void placesOrder() {}   // ok
     * }
     *
     * class CustomerServiceTest {
     *     void helper() {}              // violation: no test methods
     * }
     * }</pre>
     * </p>
     *
     * @see #HAVE_TEST_METHODS
     */
    @PublicAPI(usage = ACCESS)
    public static final ArchRule TEST_CLASSES_SHOULD_HAVE_TEST_METHODS = testClassesShouldHaveTestMethods("Test");

    /**
     * Like {@link #TEST_CLASSES_SHOULD_HAVE_TEST_METHODS}, but identifies test classes by the supplied
     * name suffixes instead of the default {@code "Test"}. A class is considered a test class if its simple name
     * ends with <b>any</b> of the given suffixes, e.g. {@code testClassesShouldHaveTestMethods("Test", "Tests", "IT")}.
     *
     * @param testClassSuffix  a suffix that identifies test classes, e.g. {@code "Tests"}
     * @param furtherSuffixes  optional additional suffixes
     * @see #TEST_CLASSES_SHOULD_HAVE_TEST_METHODS
     */
    @PublicAPI(usage = ACCESS)
    public static ArchRule testClassesShouldHaveTestMethods(String testClassSuffix, String... furtherSuffixes) {
        List<String> suffixes = new java.util.ArrayList<>();
        suffixes.add(testClassSuffix);
        suffixes.addAll(java.util.Arrays.asList(furtherSuffixes));

        DescribedPredicate<JavaClass> hasTestClassSuffix = DescribedPredicate.alwaysFalse();
        for (String suffix : suffixes) {
            hasTestClassSuffix = hasTestClassSuffix.or(
                    JavaClass.Predicates.simpleNameEndingWith(suffix));
        }

        return classes()
                .that(hasTestClassSuffix)
                .and().areNotInterfaces()
                .and().doNotHaveModifier(com.tngtech.archunit.core.domain.JavaModifier.ABSTRACT)
                .and().areNotAnnotatedWith("org.junit.jupiter.api.Disabled")
                .and().areNotAnnotatedWith("org.junit.Ignore")
                .should(HAVE_TEST_METHODS)
                .as("classes with the suffix " + describeSuffixes(suffixes) + " should have test methods")
                .because("a class named like a test that contains no tests is never executed and gives a false sense of coverage")
                .allowEmptyShould(true);
    }

    private static String describeSuffixes(List<String> suffixes) {
        return suffixes.stream().map(suffix -> "\"" + suffix + "\"").collect(java.util.stream.Collectors.joining(" or "));
    }
}
