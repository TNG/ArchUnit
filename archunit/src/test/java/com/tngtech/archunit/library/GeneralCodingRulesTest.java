package com.tngtech.archunit.library;

import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.library.testclasses.packages.correct.customsuffix.ImplementationClassWithCorrectPackageCustomSuffix;
import com.tngtech.archunit.library.testclasses.packages.correct.defaultsuffix.ImplementationClassWithCorrectPackage;
import com.tngtech.archunit.library.testclasses.packages.correct.notest.ImplementationClassWithoutTestClass;
import com.tngtech.archunit.library.testclasses.packages.correct.onedirmatching.ImplementationClassWithOneTestPackageMatchingOutOfTwo;
import com.tngtech.archunit.library.testclasses.packages.correct.twoimplementationsonetestdir1.SimpleNameThatOccursInSeveralPackages;
import com.tngtech.archunit.library.testclasses.packages.incorrect.nodirmatching.ImplementationClassWithMultipleTestsNotMatchingImplementationClassPackage;
import com.tngtech.archunit.library.testclasses.packages.incorrect.wrongsubdir.customsuffix.ImplementationClassWithWrongTestClassPackageCustomSuffix;
import com.tngtech.archunit.library.testclasses.packages.incorrect.wrongsubdir.customsuffix.subdir.ImplementationClassWithWrongTestClassPackageCustomSuffixTestingScenario;
import com.tngtech.archunit.library.testclasses.packages.incorrect.wrongsubdir.defaultsuffix.ImplementationClassWithWrongTestClassPackage;
import com.tngtech.archunit.library.testclasses.packages.incorrect.wrongsubdir.defaultsuffix.subdir.ImplementationClassWithWrongTestClassPackageTest;
import com.tngtech.archunit.library.testclasses.timeapi.incorrect.UsesJavaSqlDate;
import com.tngtech.archunit.library.testclasses.timeapi.incorrect.UsesJavaSqlTime;
import com.tngtech.archunit.library.testclasses.timeapi.incorrect.UsesJavaSqlTimestamp;
import com.tngtech.archunit.library.testclasses.timeapi.incorrect.UsesJavaUtilCalender;
import com.tngtech.archunit.library.testclasses.timeapi.incorrect.UsesJavaUtilDate;
import com.tngtech.archunit.library.testclasses.junittests.WithTestMethodTest;
import com.tngtech.archunit.library.testclasses.junittests.WithoutTestMethodTest;
import com.tngtech.archunit.library.testclasses.junittests.WithNestedTestMethodTest;
import com.tngtech.archunit.library.testclasses.junittests.WithParameterizedTestMethodTest;
import com.tngtech.archunit.library.testclasses.junittests.WithTestNgTestMethodTest;
import com.tngtech.archunit.library.testclasses.junittests.AbstractWithoutTestMethodTest;
import com.tngtech.archunit.library.testclasses.junittests.DisabledWithoutTestMethodTest;
import com.tngtech.archunit.library.testclasses.junittests.IgnoredWithoutTestMethodTest;
import com.tngtech.archunit.library.testclasses.junittests.WithoutTestMethodIT;
import com.tngtech.archunit.library.testclasses.junittests.WithoutTestMethodTests;
import com.tngtech.archunit.library.testclasses.junittests.NestedOnlyTest;
import com.tngtech.archunit.library.testclasses.junittests.DeeplyNestedOnlyTest;
import com.tngtech.archunit.library.testclasses.junittests.NestedWithoutAnyTestMethodTest;
import com.tngtech.archunit.library.testclasses.junittests.OuterWithSuffixedNestedWithoutTestMethodTest;
import com.tngtech.archunit.library.testclasses.junittests.WithCartesianTestMethodTest;
import com.tngtech.archunit.library.testclasses.junittests.WithRetryingTestMethodTest;
import com.tngtech.archunit.library.testclasses.junittests.WithMetaAnnotatedTestTemplateMethodTest;
import com.tngtech.archunit.library.testclasses.junittests.ComposedTestTemplate;
import com.tngtech.archunit.library.testclasses.junittests.WithDirectTestTemplateMethodTest;
import com.tngtech.archunit.library.testclasses.junittests.WithOnlyDisabledTestMethodTest;
import org.junit.Test;

import static com.tngtech.archunit.core.domain.JavaConstructor.CONSTRUCTOR_NAME;
import static com.tngtech.archunit.library.GeneralCodingRules.ASSERTIONS_SHOULD_HAVE_DETAIL_MESSAGE;
import static com.tngtech.archunit.library.GeneralCodingRules.DEPRECATED_API_SHOULD_NOT_BE_USED;
import static com.tngtech.archunit.library.GeneralCodingRules.NO_CLASSES_SHOULD_ACCESS_STANDARD_STREAMS;
import static com.tngtech.archunit.library.GeneralCodingRules.OLD_DATE_AND_TIME_CLASSES_SHOULD_NOT_BE_USED;
import static com.tngtech.archunit.library.GeneralCodingRules.TEST_CLASSES_SHOULD_HAVE_TEST_METHODS;
import static com.tngtech.archunit.library.GeneralCodingRules.testClassesShouldHaveTestMethods;
import static com.tngtech.archunit.library.GeneralCodingRules.testClassesShouldResideInTheSamePackageAsImplementation;
import static com.tngtech.archunit.testutil.Assertions.assertThatRule;

public class GeneralCodingRulesTest {

    @Test
    public void test_class_in_same_package_should_fail_when_test_class_reside_in_different_package_as_implementation() {
        assertThatRule(testClassesShouldResideInTheSamePackageAsImplementation())
                .checking(new ClassFileImporter().importPackagesOf(ImplementationClassWithWrongTestClassPackage.class))
                .hasOnlyOneViolationWithStandardPattern(ImplementationClassWithWrongTestClassPackageTest.class,
                        "does not reside in same package as implementation class <" + ImplementationClassWithWrongTestClassPackage.class.getName()
                                + ">");
    }

    @Test
    public void test_class_in_same_package_should_fail_when_test_class_reside_in_different_package_as_implementation_with_custom_suffix() {
        assertThatRule(testClassesShouldResideInTheSamePackageAsImplementation("TestingScenario"))
                .checking(new ClassFileImporter().importPackagesOf(ImplementationClassWithWrongTestClassPackageCustomSuffix.class))
                .hasOnlyOneViolationWithStandardPattern(ImplementationClassWithWrongTestClassPackageCustomSuffixTestingScenario.class,
                        "does not reside in same package as implementation class <"
                                + ImplementationClassWithWrongTestClassPackageCustomSuffix.class.getName() + ">");
    }

    @Test
    public void test_class_in_same_package_should_pass_when_test_class_and_implementation_class_reside_in_the_same_package() {
        assertThatRule(testClassesShouldResideInTheSamePackageAsImplementation())
                .checking(new ClassFileImporter().importPackagesOf(ImplementationClassWithCorrectPackage.class))
                .hasNoViolation();
    }

    @Test
    public void test_class_in_same_package_should_pass_when_test_class_and_implementation_class_reside_in_the_same_package_with_custom_suffix() {
        assertThatRule(testClassesShouldResideInTheSamePackageAsImplementation("TestingScenario"))
                .checking(new ClassFileImporter().importPackagesOf(ImplementationClassWithCorrectPackageCustomSuffix.class))
                .hasNoViolation();
    }

    @Test
    public void should_pass_when_test_class_is_missing_and_only_implementation_provided() {
        assertThatRule(testClassesShouldResideInTheSamePackageAsImplementation())
                .checking(new ClassFileImporter().importPackagesOf(ImplementationClassWithoutTestClass.class))
                .hasNoViolation();
    }

    @Test
    public void should_pass_when_one_of_multiple_matching_test_classes_resides_in_the_implementation_package() {
        assertThatRule(testClassesShouldResideInTheSamePackageAsImplementation())
                .checking(new ClassFileImporter().importPackagesOf(ImplementationClassWithOneTestPackageMatchingOutOfTwo.class))
                .hasNoViolation();
    }

    @Test
    public void should_not_pass_when_none_of_multiple_matching_test_classes_resides_in_implementation_package() {
        assertThatRule(testClassesShouldResideInTheSamePackageAsImplementation())
                .checking(new ClassFileImporter().importPackagesOf(ImplementationClassWithMultipleTestsNotMatchingImplementationClassPackage.class))
                .hasNumberOfViolations(2)
                .hasViolationWithStandardPattern(
                        com.tngtech.archunit.library.testclasses.packages.incorrect.nodirmatching.wrongdir1.ImplementationClassWithMultipleTestsNotMatchingImplementationClassPackageTest.class,
                        "does not reside in same package as implementation class <"
                                + ImplementationClassWithMultipleTestsNotMatchingImplementationClassPackage.class.getName() + ">"
                )
                .hasViolationWithStandardPattern(
                        com.tngtech.archunit.library.testclasses.packages.incorrect.nodirmatching.wrongdir2.ImplementationClassWithMultipleTestsNotMatchingImplementationClassPackageTest.class,
                        "does not reside in same package as implementation class <"
                                + ImplementationClassWithMultipleTestsNotMatchingImplementationClassPackage.class.getName() + ">"
                );
    }

    @Test
    public void should_pass_when_only_one_of_two_implementations_have_test_class_and_it_is_in_implementation_package() {
        assertThatRule(testClassesShouldResideInTheSamePackageAsImplementation())
                .checking(new ClassFileImporter().importPackagesOf(
                        SimpleNameThatOccursInSeveralPackages.class,
                        com.tngtech.archunit.library.testclasses.packages.incorrect.twoimplementationsonetestdir2.SimpleNameThatOccursInSeveralPackages.class
                ))
                .hasNoViolation();
    }

    @Test
    public void ASSERTIONS_SHOULD_HAVE_DETAIL_MESSAGE_should_fail_on_assert_without_detail_message() {
        @SuppressWarnings("unused")
        class InvalidAssertions {
            void f(int x) {
                assert x > 0;
            }

            void f() {
                throw new AssertionError();
            }
        }
        assertThatRule(ASSERTIONS_SHOULD_HAVE_DETAIL_MESSAGE)
                .checking(new ClassFileImporter().importClasses(InvalidAssertions.class))
                .hasNumberOfViolations(2)
                .hasViolationContaining("Method <%s.f(int)> calls constructor <%s.<init>()>",
                        InvalidAssertions.class.getName(), AssertionError.class.getName())
                .hasViolationContaining("Method <%s.f()> calls constructor <%s.<init>()>",
                        InvalidAssertions.class.getName(), AssertionError.class.getName());
    }

    @Test
    public void ASSERTIONS_SHOULD_HAVE_DETAIL_MESSAGE_should_accept_assert_with_detail_message() {
        @SuppressWarnings("unused")
        class ValidAssertions {
            void f(int x) {
                assert x > 0 : "argument should be positive";
            }

            void f() {
                throw new AssertionError("f() should not be called");
            }
        }
        assertThatRule(ASSERTIONS_SHOULD_HAVE_DETAIL_MESSAGE)
                .checking(new ClassFileImporter().importClasses(ValidAssertions.class))
                .hasNoViolation();
    }

    @Test
    public void DEPRECATED_API_SHOULD_NOT_BE_USED_should_fail_on_call_to_deprecated_method() {
        @SuppressWarnings("DeprecatedIsStillUsed")
        class ClassWithDeprecatedMembers {
            @Deprecated
            int target;

            @Deprecated
            ClassWithDeprecatedMembers() {
            }

            @Deprecated
            void target() {
            }
        }
        @SuppressWarnings("DeprecatedIsStillUsed")
        @Deprecated
        class DeprecatedClass {
            int target;

            void target() {
            }
        }
        @SuppressWarnings("unused")
        class Origin {
            @DeprecatedAnnotation
            void origin() {
                ClassWithDeprecatedMembers instanceOfClassWithDeprecatedMembers = new ClassWithDeprecatedMembers();
                instanceOfClassWithDeprecatedMembers.target++;
                instanceOfClassWithDeprecatedMembers.target();
                DeprecatedClass instanceOfDeprecatedClass = new DeprecatedClass();
                instanceOfDeprecatedClass.target++;
                instanceOfDeprecatedClass.target();
                Class<?> deprecatedClass = DeprecatedClass.class;
            }
        }

        String innerClassConstructor = CONSTRUCTOR_NAME + "(" + GeneralCodingRulesTest.class.getName() + ")";
        String violatingMethod = "Method <" + Origin.class.getName() + ".origin()>";
        assertThatRule(DEPRECATED_API_SHOULD_NOT_BE_USED)
                .hasDescriptionContaining("no classes should access @Deprecated members or should depend on @Deprecated classes, because there should be a better alternative")
                .checking(new ClassFileImporter().importClasses(Origin.class, ClassWithDeprecatedMembers.class, DeprecatedClass.class))
                .hasNumberOfViolations(10)
                .hasViolationContaining("%s calls constructor <%s.%s>", violatingMethod, ClassWithDeprecatedMembers.class.getName(), innerClassConstructor)
                .hasViolationContaining("%s gets field <%s.target>", violatingMethod, ClassWithDeprecatedMembers.class.getName())
                .hasViolationContaining("%s sets field <%s.target>", violatingMethod, ClassWithDeprecatedMembers.class.getName())
                .hasViolationContaining("%s calls method <%s.target()>", violatingMethod, ClassWithDeprecatedMembers.class.getName())
                .hasViolationContaining("%s calls constructor <%s.%s>", violatingMethod, DeprecatedClass.class.getName(), innerClassConstructor)
                .hasViolationContaining("%s gets field <%s.target>", violatingMethod, DeprecatedClass.class.getName())
                .hasViolationContaining("%s sets field <%s.target>", violatingMethod, DeprecatedClass.class.getName())
                .hasViolationContaining("%s calls method <%s.target()>", violatingMethod, DeprecatedClass.class.getName())
                .hasViolationContaining("%s is annotated with <%s>", violatingMethod, DeprecatedAnnotation.class.getName())
                .hasViolationContaining("%s references class object <%s>", violatingMethod, DeprecatedClass.class.getName());
    }

    @Deprecated
    @SuppressWarnings("DeprecatedIsStillUsed")
    private @interface DeprecatedAnnotation {
    }

    @Test
    public void NO_CLASSES_SHOULD_ACCESS_STANDARD_STREAMS_should_fail_on_System_out_and_err_and_printStackTrace() {
        @SuppressWarnings("unused")
        class AccessesStandardStreams {
            void write() {
                System.out.println("out");
                System.err.println("err");
            }

            void stackTrace(Exception e) {
                e.printStackTrace();
            }
        }

        assertThatRule(NO_CLASSES_SHOULD_ACCESS_STANDARD_STREAMS)
                .checking(new ClassFileImporter().importClasses(AccessesStandardStreams.class))
                .hasNumberOfViolations(3)
                .hasViolationContaining("gets field <java.lang.System.out>")
                .hasViolationContaining("gets field <java.lang.System.err>")
                .hasViolationContaining("calls method <%s.printStackTrace()>", Exception.class.getName());
    }

    @Test
    public void OLD_DATE_AND_TIME_CLASSES_SHOULD_NOT_BE_USED_should_fail_when_class_uses_java_util_date() {
        assertThatRule(OLD_DATE_AND_TIME_CLASSES_SHOULD_NOT_BE_USED)
                .hasDescription("java.time API should be used, because legacy date/time APIs have been replaced since Java 8 (JSR 310)")
                .checking(new ClassFileImporter().importClasses(UsesJavaUtilDate.class))
                .hasViolationContaining("calls method <java.util.Date");
    }

    @Test
    public void OLD_DATE_AND_TIME_CLASSES_SHOULD_NOT_BE_USED_should_fail_when_class_uses_java_sql_timestamp() {
        assertThatRule(OLD_DATE_AND_TIME_CLASSES_SHOULD_NOT_BE_USED)
                .hasDescription("java.time API should be used, because legacy date/time APIs have been replaced since Java 8 (JSR 310)")
                .checking(new ClassFileImporter().importClasses(UsesJavaSqlTimestamp.class))
                .hasViolationContaining("calls constructor <java.sql.Timestamp");
    }

    @Test
    public void OLD_DATE_AND_TIME_CLASSES_SHOULD_NOT_BE_USED_should_fail_when_class_uses_java_sql_time() {
        assertThatRule(OLD_DATE_AND_TIME_CLASSES_SHOULD_NOT_BE_USED)
                .hasDescription("java.time API should be used, because legacy date/time APIs have been replaced since Java 8 (JSR 310)")
                .checking(new ClassFileImporter().importClasses(UsesJavaSqlTime.class))
                .hasViolationContaining("calls constructor <java.sql.Time");
    }

    @Test
    public void OLD_DATE_AND_TIME_CLASSES_SHOULD_NOT_BE_USED_should_fail_when_class_uses_java_sql_date() {
        assertThatRule(OLD_DATE_AND_TIME_CLASSES_SHOULD_NOT_BE_USED)
                .hasDescription("java.time API should be used, because legacy date/time APIs have been replaced since Java 8 (JSR 310)")
                .checking(new ClassFileImporter().importClasses(UsesJavaSqlDate.class))
                .hasViolationContaining("calls constructor <java.sql.Date");
    }

    @Test
    public void OLD_DATE_AND_TIME_CLASSES_SHOULD_NOT_BE_USED_should_fail_when_class_uses_java_util_calender() {
        assertThatRule(OLD_DATE_AND_TIME_CLASSES_SHOULD_NOT_BE_USED)
                .hasDescription("java.time API should be used, because legacy date/time APIs have been replaced since Java 8 (JSR 310)")
                .checking(new ClassFileImporter().importClasses(UsesJavaUtilCalender.class))
                .hasViolationContaining("calls method <java.util.Calendar");
    }

    @Test
    public void TEST_CLASSES_SHOULD_HAVE_TEST_METHODS_should_fail_when_test_class_has_no_test_methods() {
        assertThatRule(TEST_CLASSES_SHOULD_HAVE_TEST_METHODS)
                .checking(new ClassFileImporter().importClasses(WithoutTestMethodTest.class))
                .hasOnlyOneViolationWithStandardPattern(WithoutTestMethodTest.class, "does not have test methods");
    }

    @Test
    public void TEST_CLASSES_SHOULD_HAVE_TEST_METHODS_should_pass_when_test_class_has_test_method() {
        assertThatRule(TEST_CLASSES_SHOULD_HAVE_TEST_METHODS)
                .checking(new ClassFileImporter().importClasses(WithTestMethodTest.class))
                .hasNoViolation();
    }

    @Test
    public void TEST_CLASSES_SHOULD_HAVE_TEST_METHODS_should_pass_when_only_nested_class_has_test_method() {
        assertThatRule(TEST_CLASSES_SHOULD_HAVE_TEST_METHODS)
                .checking(new ClassFileImporter().importClasses(WithNestedTestMethodTest.class, WithNestedTestMethodTest.Inner.class))
                .hasNoViolation();
    }

    @Test
    public void TEST_CLASSES_SHOULD_HAVE_TEST_METHODS_should_pass_for_testng_test_annotation() {
        assertThatRule(TEST_CLASSES_SHOULD_HAVE_TEST_METHODS)
                .checking(new ClassFileImporter().importClasses(WithTestNgTestMethodTest.class))
                .hasNoViolation();
    }

    @Test
    public void TEST_CLASSES_SHOULD_HAVE_TEST_METHODS_should_pass_for_junit_jupiter_parameterized_test_annotation() {
        assertThatRule(TEST_CLASSES_SHOULD_HAVE_TEST_METHODS)
                .checking(new ClassFileImporter().importClasses(WithParameterizedTestMethodTest.class))
                .hasNoViolation();
    }

    @Test
    public void TEST_CLASSES_SHOULD_HAVE_TEST_METHODS_should_ignore_abstract_classes() {
        assertThatRule(TEST_CLASSES_SHOULD_HAVE_TEST_METHODS)
                .checking(new ClassFileImporter().importClasses(AbstractWithoutTestMethodTest.class, WithTestMethodTest.class))
                .hasNoViolation();
    }

    @Test
    public void TEST_CLASSES_SHOULD_HAVE_TEST_METHODS_should_ignore_disabled_classes() {
        assertThatRule(TEST_CLASSES_SHOULD_HAVE_TEST_METHODS)
                .checking(new ClassFileImporter().importClasses(DisabledWithoutTestMethodTest.class, WithTestMethodTest.class))
                .hasNoViolation();
    }

    @Test
    public void TEST_CLASSES_SHOULD_HAVE_TEST_METHODS_should_ignore_junit4_ignored_classes() {
        assertThatRule(TEST_CLASSES_SHOULD_HAVE_TEST_METHODS)
                .checking(new ClassFileImporter().importClasses(IgnoredWithoutTestMethodTest.class, WithTestMethodTest.class))
                .hasNoViolation();
    }

    @Test
    public void TEST_CLASSES_SHOULD_HAVE_TEST_METHODS_should_pass_when_there_are_no_test_classes() {
        assertThatRule(TEST_CLASSES_SHOULD_HAVE_TEST_METHODS)
                .checking(new ClassFileImporter().importClasses(AbstractWithoutTestMethodTest.class))
                .hasNoViolation();
    }

    @Test
    public void testClassesShouldHaveTestMethods_with_custom_suffix_should_fail_for_class_with_that_suffix() {
        assertThatRule(testClassesShouldHaveTestMethods("Tests"))
                .hasDescription("classes with the suffix \"Tests\" should have test methods, "
                        + "because a class named like a test that contains no tests is never executed and gives a false sense of coverage")
                .checking(new ClassFileImporter().importClasses(WithoutTestMethodTests.class, WithoutTestMethodTest.class))
                .hasOnlyOneViolationWithStandardPattern(WithoutTestMethodTests.class, "does not have test methods");
    }

    @Test
    public void testClassesShouldHaveTestMethods_with_multiple_suffixes_should_check_all_of_them() {
        assertThatRule(testClassesShouldHaveTestMethods("Tests", "IT"))
                .checking(new ClassFileImporter().importClasses(
                        WithoutTestMethodTests.class, WithoutTestMethodIT.class, WithoutTestMethodTest.class, WithTestMethodTest.class))
                .hasViolationContaining(WithoutTestMethodTests.class.getName())
                .hasViolationContaining(WithoutTestMethodIT.class.getName());
    }

    @Test
    public void TEST_CLASSES_SHOULD_HAVE_TEST_METHODS_should_only_use_Test_suffix_by_default() {
        assertThatRule(TEST_CLASSES_SHOULD_HAVE_TEST_METHODS)
                .checking(new ClassFileImporter().importClasses(WithoutTestMethodTests.class, WithoutTestMethodIT.class))
                .hasNoViolation();
    }

    @Test
    public void TEST_CLASSES_SHOULD_HAVE_TEST_METHODS_should_pass_when_only_junit5_nested_class_has_test_method() {
        assertThatRule(TEST_CLASSES_SHOULD_HAVE_TEST_METHODS)
                .checking(new ClassFileImporter().importClasses(NestedOnlyTest.class, NestedOnlyTest.WhenEmpty.class))
                .hasNoViolation();
    }

    @Test
    public void TEST_CLASSES_SHOULD_HAVE_TEST_METHODS_should_pass_when_only_deeply_nested_class_has_test_method() {
        assertThatRule(TEST_CLASSES_SHOULD_HAVE_TEST_METHODS)
                .checking(new ClassFileImporter().importClasses(
                        DeeplyNestedOnlyTest.class,
                        DeeplyNestedOnlyTest.Level1.class,
                        DeeplyNestedOnlyTest.Level1.Level2.class))
                .hasNoViolation();
    }

    @Test
    public void TEST_CLASSES_SHOULD_HAVE_TEST_METHODS_should_fail_when_neither_class_nor_nested_classes_have_test_methods() {
        assertThatRule(TEST_CLASSES_SHOULD_HAVE_TEST_METHODS)
                .checking(new ClassFileImporter().importClasses(
                        NestedWithoutAnyTestMethodTest.class, NestedWithoutAnyTestMethodTest.Level1.class))
                .hasOnlyOneViolationWithStandardPattern(NestedWithoutAnyTestMethodTest.class, "does not have test methods");
    }

    @Test
    public void TEST_CLASSES_SHOULD_HAVE_TEST_METHODS_should_check_nested_class_with_suffix_on_its_own() {
        assertThatRule(TEST_CLASSES_SHOULD_HAVE_TEST_METHODS)
                .checking(new ClassFileImporter().importClasses(
                        OuterWithSuffixedNestedWithoutTestMethodTest.class,
                        OuterWithSuffixedNestedWithoutTestMethodTest.InnerWithoutTestMethodTest.class))
                .hasOnlyOneViolationContaining(
                        OuterWithSuffixedNestedWithoutTestMethodTest.InnerWithoutTestMethodTest.class.getName() + "> does not have test methods");
    }

    @Test
    public void TEST_CLASSES_SHOULD_HAVE_TEST_METHODS_should_pass_for_junit_pioneer_cartesian_test_annotation() {
        assertThatRule(TEST_CLASSES_SHOULD_HAVE_TEST_METHODS)
                .checking(new ClassFileImporter().importClasses(WithCartesianTestMethodTest.class))
                .hasNoViolation();
    }

    @Test
    public void TEST_CLASSES_SHOULD_HAVE_TEST_METHODS_should_pass_for_junit_pioneer_retrying_test_annotation() {
        assertThatRule(TEST_CLASSES_SHOULD_HAVE_TEST_METHODS)
                .checking(new ClassFileImporter().importClasses(WithRetryingTestMethodTest.class))
                .hasNoViolation();
    }

    @Test
    public void TEST_CLASSES_SHOULD_HAVE_TEST_METHODS_should_pass_for_annotation_meta_annotated_with_test_template() {
        assertThatRule(TEST_CLASSES_SHOULD_HAVE_TEST_METHODS)
                .checking(new ClassFileImporter().importClasses(
                        WithMetaAnnotatedTestTemplateMethodTest.class, ComposedTestTemplate.class))
                .hasNoViolation();
    }

    @Test
    public void TEST_CLASSES_SHOULD_HAVE_TEST_METHODS_should_pass_for_method_directly_annotated_with_test_template() {
        assertThatRule(TEST_CLASSES_SHOULD_HAVE_TEST_METHODS)
                .checking(new ClassFileImporter().importClasses(WithDirectTestTemplateMethodTest.class))
                .hasNoViolation();
    }

    @Test
    public void TEST_CLASSES_SHOULD_HAVE_TEST_METHODS_should_pass_when_only_test_method_is_disabled() {
        assertThatRule(TEST_CLASSES_SHOULD_HAVE_TEST_METHODS)
                .checking(new ClassFileImporter().importClasses(WithOnlyDisabledTestMethodTest.class))
                .hasNoViolation();
    }
}
