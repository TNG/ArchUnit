package com.tngtech.archunit.core.importer;

import java.io.File;
import java.io.PrintStream;
import java.io.Serializable;
import java.nio.Buffer;
import java.nio.file.FileSystem;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Optional;
import java.util.Map;
import java.util.function.Supplier;
import java.util.stream.Stream;

import com.google.common.collect.ImmutableList;
import com.tngtech.archunit.ArchConfiguration;
import com.tngtech.archunit.core.domain.InstanceofCheck;
import com.tngtech.archunit.core.domain.JavaAnnotation;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaConstructor;
import com.tngtech.archunit.core.domain.JavaConstructorCall;
import com.tngtech.archunit.core.domain.JavaConstructorReference;
import com.tngtech.archunit.core.domain.JavaEnumConstant;
import com.tngtech.archunit.core.domain.JavaField;
import com.tngtech.archunit.core.domain.JavaFieldAccess;
import com.tngtech.archunit.core.domain.JavaMethod;
import com.tngtech.archunit.core.domain.JavaMethodCall;
import com.tngtech.archunit.core.domain.JavaMethodReference;
import com.tngtech.archunit.core.domain.JavaPackage;
import com.tngtech.archunit.core.domain.JavaParameterizedType;
import com.tngtech.archunit.core.domain.JavaType;
import com.tngtech.archunit.core.domain.JavaWildcardType;
import com.tngtech.archunit.core.domain.ReferencedClassObject;
import com.tngtech.archunit.core.domain.ThrowsDeclaration;
import com.tngtech.archunit.core.domain.TryCatchBlock;
import com.tngtech.archunit.core.domain.properties.HasAnnotations;
import com.tngtech.archunit.core.importer.DependencyResolutionProcessTestUtils.ImporterWithAdjustedResolutionRuns;
import com.tngtech.archunit.core.importer.testexamples.OtherClass;
import com.tngtech.archunit.core.importer.testexamples.SomeAnnotation;
import com.tngtech.archunit.core.importer.testexamples.annotatedclassimport.ClassWithUnimportedAnnotation;
import com.tngtech.archunit.core.importer.testexamples.annotatedparameters.ClassWithMethodWithAnnotatedParameters;
import com.tngtech.archunit.core.importer.testexamples.annotatedparameters.ClassWithMethodWithAnnotatedParameters.SomeParameterAnnotation;
import com.tngtech.archunit.core.importer.testexamples.annotationfieldimport.ClassWithAnnotatedFields;
import com.tngtech.archunit.core.importer.testexamples.annotationmethodimport.ClassWithAnnotatedMethods;
import com.tngtech.archunit.core.importer.testexamples.annotationmethodimport.ClassWithAnnotatedMethods.MethodAnnotationWithEnumAndArrayValue;
import com.tngtech.archunit.core.importer.testexamples.annotationresolution.AnotherAnnotationWithAnnotationParameter;
import com.tngtech.archunit.core.importer.testexamples.annotationresolution.SomeAnnotationWithAnnotationParameter;
import com.tngtech.archunit.core.importer.testexamples.annotationresolution.SomeAnnotationWithClassParameter;
import com.tngtech.archunit.core.importer.testexamples.classhierarchyresolution.Child;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import com.tngtech.archunit.core.importer.testexamples.packageinforesolution.ClassThatReferencesOtherClass;
import org.assertj.core.api.Assertions;

import static com.google.common.collect.Iterables.getOnlyElement;
import static com.tngtech.archunit.core.importer.ClassFileImporterTestUtils.getMethodCallsFromClassWithoutAutomaticNullCheck;
import static com.tngtech.archunit.core.importer.DependencyResolutionProcess.MAX_ITERATIONS_FOR_ACCESSES_TO_TYPES_PROPERTY_NAME;
import static com.tngtech.archunit.core.importer.DependencyResolutionProcess.MAX_ITERATIONS_FOR_ANNOTATION_TYPES_PROPERTY_NAME;
import static com.tngtech.archunit.core.importer.DependencyResolutionProcess.MAX_ITERATIONS_FOR_ENCLOSING_TYPES_DEFAULT_VALUE;
import static com.tngtech.archunit.core.importer.DependencyResolutionProcess.MAX_ITERATIONS_FOR_ENCLOSING_TYPES_PROPERTY_NAME;
import static com.tngtech.archunit.core.importer.DependencyResolutionProcess.MAX_ITERATIONS_FOR_GENERIC_SIGNATURE_TYPES_DEFAULT_VALUE;
import static com.tngtech.archunit.core.importer.DependencyResolutionProcess.MAX_ITERATIONS_FOR_GENERIC_SIGNATURE_TYPES_PROPERTY_NAME;
import static com.tngtech.archunit.core.importer.DependencyResolutionProcess.MAX_ITERATIONS_FOR_MEMBER_TYPES_PROPERTY_NAME;
import static com.tngtech.archunit.core.importer.DependencyResolutionProcess.MAX_ITERATIONS_FOR_SUPERTYPES_PROPERTY_NAME;
import static com.tngtech.archunit.core.importer.DependencyResolutionProcess.MAX_ITERATIONS_FOR_PACKAGE_INFO_PROPERTY_NAME;
import static com.tngtech.archunit.core.importer.testexamples.SomeEnum.OTHER_VALUE;
import static com.tngtech.archunit.core.importer.testexamples.SomeEnum.SOME_VALUE;
import static com.tngtech.archunit.core.importer.testexamples.annotatedparameters.ClassWithMethodWithAnnotatedParameters.methodWithOneAnnotatedParameterWithTwoAnnotations;
import static com.tngtech.archunit.core.importer.testexamples.annotationmethodimport.ClassWithAnnotatedMethods.methodAnnotatedWithAnnotationFromParentPackage;
import static com.tngtech.archunit.testutil.ArchConfigurationRule.resetConfigurationAround;
import static com.tngtech.archunit.testutil.Assertions.assertThat;
import static com.tngtech.archunit.testutil.Assertions.assertThatAnnotation;
import static com.tngtech.archunit.testutil.Assertions.assertThatType;
import static com.tngtech.archunit.testutil.assertion.JavaAnnotationAssertion.annotationProperty;
import static org.junit.jupiter.params.provider.Arguments.arguments;

public class ClassFileImporterAutomaticResolutionTest {

    @Test
    public void automatically_resolves_field_types() {
        @SuppressWarnings("unused")
        class FieldTypeWithoutAnyFurtherReference {
            String field;
        }

        JavaClass javaClass = ImporterWithAdjustedResolutionRuns.disableAllIterationsExcept(MAX_ITERATIONS_FOR_MEMBER_TYPES_PROPERTY_NAME)
                .importClass(FieldTypeWithoutAnyFurtherReference.class);

        assertThat(javaClass.getField("field").getRawType()).as("field type").isFullyImported(true);
    }

    @Test
    public void automatically_resolves_constructor_parameter_types() {
        @SuppressWarnings("unused")
        class ConstructorParameterTypesWithoutAnyFurtherReference {
            ConstructorParameterTypesWithoutAnyFurtherReference(FileSystem constructorParam1, Buffer constructorParam2) {
            }
        }

        JavaClass javaClass = ImporterWithAdjustedResolutionRuns.disableAllIterationsExcept(MAX_ITERATIONS_FOR_MEMBER_TYPES_PROPERTY_NAME)
                .importClass(ConstructorParameterTypesWithoutAnyFurtherReference.class);

        JavaConstructor constructor = javaClass.getConstructor(getClass(), FileSystem.class, Buffer.class);
        assertThat(constructor.getRawParameterTypes().get(0)).as("constructor parameter type").isFullyImported(true);
        assertThat(constructor.getRawParameterTypes().get(1)).as("constructor parameter type").isFullyImported(true);
    }

    @Test
    public void automatically_resolves_method_return_types() {
        @SuppressWarnings("unused")
        class MemberTypesWithoutAnyFurtherReference {
            File returnType() {
                return null;
            }
        }

        JavaClass javaClass = ImporterWithAdjustedResolutionRuns.disableAllIterationsExcept(MAX_ITERATIONS_FOR_MEMBER_TYPES_PROPERTY_NAME)
                .importClass(MemberTypesWithoutAnyFurtherReference.class);

        assertThat(javaClass.getMethod("returnType").getRawReturnType()).as("method return type").isFullyImported(true);
    }

    @Test
    public void automatically_resolves_method_parameter_types() {
        @SuppressWarnings("unused")
        class MemberTypesWithoutAnyFurtherReference {
            void methodParameters(Path methodParam1, PrintStream methodParam2) {
            }
        }

        JavaClass javaClass = ImporterWithAdjustedResolutionRuns.disableAllIterationsExcept(MAX_ITERATIONS_FOR_MEMBER_TYPES_PROPERTY_NAME)
                .importClass(MemberTypesWithoutAnyFurtherReference.class);

        JavaMethod method = javaClass.getMethod("methodParameters", Path.class, PrintStream.class);
        assertThat(method.getRawParameterTypes().get(0)).as("method parameter type").isFullyImported(true);
        assertThat(method.getRawParameterTypes().get(1)).as("method parameter type").isFullyImported(true);
    }

    @Test
    public void automatically_resolves_class_hierarchy() {
        JavaClass child = ImporterWithAdjustedResolutionRuns.disableAllIterationsExcept(MAX_ITERATIONS_FOR_SUPERTYPES_PROPERTY_NAME)
                .importClass(Child.class);

        JavaClass parent = child.getRawSuperclass().get();
        assertThat(parent).isFullyImported(true);

        JavaClass grandparent = parent.getRawSuperclass().get();
        assertThat(grandparent).isFullyImported(true);

        JavaClass parentInterfaceDirect = getOnlyElement(child.getRawInterfaces());
        assertThat(parentInterfaceDirect).isFullyImported(true);

        JavaClass grandParentInterfaceDirect = getOnlyElement(parentInterfaceDirect.getRawInterfaces());
        assertThat(grandParentInterfaceDirect).isFullyImported(true);

        JavaClass grandParentInterfaceIndirect = getOnlyElement(getOnlyElement(grandparent.getRawInterfaces()).getRawInterfaces());
        assertThat(grandParentInterfaceIndirect).isFullyImported(true);
    }

    @Test
    public void automatically_resolves_class_annotations() {
        JavaClass clazz = ImporterWithAdjustedResolutionRuns.disableAllIterationsExcept(MAX_ITERATIONS_FOR_ANNOTATION_TYPES_PROPERTY_NAME)
                .importClass(ClassWithUnimportedAnnotation.class);

        JavaAnnotation<?> annotation = clazz.getAnnotationOfType(SomeAnnotation.class.getName());

        assertThat(annotation.getRawType()).isFullyImported(true);

        assertThat(annotation.get("mandatory")).contains("mandatory");
        assertThat(annotation.get("optional")).contains("optional");
        assertThat((JavaEnumConstant) annotation.get("mandatoryEnum").get()).isEquivalentTo(SOME_VALUE);
        assertThat((JavaEnumConstant) annotation.get("optionalEnum").get()).isEquivalentTo(OTHER_VALUE);

        SomeAnnotation reflected = clazz.getAnnotationOfType(SomeAnnotation.class);
        assertThat(reflected.mandatory()).isEqualTo("mandatory");
        assertThat(reflected.optional()).isEqualTo("optional");
        assertThat(reflected.mandatoryEnum()).isEqualTo(SOME_VALUE);
        assertThat(reflected.optionalEnum()).isEqualTo(OTHER_VALUE);
    }

    @Test
    public void automatically_resolves_field_annotations() {
        JavaClass clazz = ImporterWithAdjustedResolutionRuns.disableAllIterationsExcept(MAX_ITERATIONS_FOR_ANNOTATION_TYPES_PROPERTY_NAME)
                .importClass(ClassWithAnnotatedFields.class);

        JavaAnnotation<?> annotation = clazz.getField("fieldAnnotatedWithAnnotationFromParentPackage")
                .getAnnotationOfType(SomeAnnotation.class.getName());

        assertThat(annotation.getRawType()).isFullyImported(true);

        assertThat(annotation.get("mandatory")).contains("mandatory");
        assertThat(annotation.get("optional")).contains("optional");

        SomeAnnotation reflected = annotation.as(SomeAnnotation.class);
        assertThat(reflected.mandatory()).isEqualTo("mandatory");
        assertThat(reflected.optional()).isEqualTo("optional");
    }

    @Test
    public void automatically_resolves_method_annotations() {
        JavaClass clazz = ImporterWithAdjustedResolutionRuns.disableAllIterationsExcept(MAX_ITERATIONS_FOR_ANNOTATION_TYPES_PROPERTY_NAME)
                .importClass(ClassWithAnnotatedMethods.class);

        JavaAnnotation<?> annotation = clazz.getMethod(methodAnnotatedWithAnnotationFromParentPackage)
                .getAnnotationOfType(SomeAnnotation.class.getName());

        assertThat(annotation.getRawType()).isFullyImported(true);

        assertThat(annotation.get("mandatory")).contains("mandatory");
        assertThat(annotation.get("optional")).contains("optional");

        SomeAnnotation reflected = annotation.as(SomeAnnotation.class);
        assertThat(reflected.mandatory()).isEqualTo("mandatory");
        assertThat(reflected.optional()).isEqualTo("optional");
    }

    @Test
    public void automatically_resolves_constructor_annotations() {
        JavaClass clazz = ImporterWithAdjustedResolutionRuns.disableAllIterationsExcept(MAX_ITERATIONS_FOR_ANNOTATION_TYPES_PROPERTY_NAME)
                .importClass(ClassWithAnnotatedMethods.class);

        JavaAnnotation<?> annotation = clazz.getConstructor()
                .getAnnotationOfType(MethodAnnotationWithEnumAndArrayValue.class.getName());

        assertThat(annotation.getRawType()).isFullyImported(true);

        assertThat((JavaEnumConstant) annotation.get("value").get()).isEquivalentTo(OTHER_VALUE);

        MethodAnnotationWithEnumAndArrayValue reflected = annotation.as(MethodAnnotationWithEnumAndArrayValue.class);
        assertThat(reflected.value()).isEqualTo(OTHER_VALUE);
    }

    @Test
    public void automatically_resolves_parameter_annotations() {
        JavaClass clazz = ImporterWithAdjustedResolutionRuns.disableAllIterationsExcept(MAX_ITERATIONS_FOR_ANNOTATION_TYPES_PROPERTY_NAME)
                .importClass(ClassWithMethodWithAnnotatedParameters.class);

        JavaAnnotation<?> annotation = clazz.getMethod(methodWithOneAnnotatedParameterWithTwoAnnotations, String.class)
                .getParameters().get(0)
                .getAnnotationOfType(SomeParameterAnnotation.class.getName());

        assertThat(annotation.getRawType()).isFullyImported(true);

        assertThat((JavaEnumConstant) annotation.get("value").get()).isEquivalentTo(OTHER_VALUE);
        assertThat((JavaEnumConstant) annotation.get("valueWithDefault").get()).isEquivalentTo(SOME_VALUE);

        SomeParameterAnnotation reflected = annotation.as(SomeParameterAnnotation.class);
        assertThat(reflected.value()).isEqualTo(OTHER_VALUE);
        assertThat(reflected.valueWithDefault()).isEqualTo(SOME_VALUE);
    }

    @Test
    public void automatically_resolves_meta_annotation_types() {
        JavaClass javaClass = ImporterWithAdjustedResolutionRuns.disableAllIterationsExcept(MAX_ITERATIONS_FOR_ANNOTATION_TYPES_PROPERTY_NAME)
                .importClass(MetaAnnotatedClass.class);
        JavaAnnotation<JavaClass> someAnnotation = javaClass.getAnnotationOfType(MetaAnnotatedAnnotation.class.getName());
        JavaAnnotation<JavaClass> someMetaAnnotation = someAnnotation.getRawType()
                .getAnnotationOfType(SomeMetaAnnotation.class.getName());
        JavaAnnotation<JavaClass> someMetaMetaAnnotation = someMetaAnnotation.getRawType()
                .getAnnotationOfType(SomeMetaMetaAnnotation.class.getName());
        JavaAnnotation<JavaClass> someMetaMetaMetaAnnotation = someMetaMetaAnnotation.getRawType()
                .getAnnotationOfType(SomeMetaMetaMetaAnnotationWithParameters.class.getName());

        assertThatType(someMetaMetaMetaAnnotation.getType()).matches(SomeMetaMetaMetaAnnotationWithParameters.class);
    }

    static Stream<HasAnnotations<?>> elementsAnnotatedWithSomeAnnotation() {
        ImporterWithAdjustedResolutionRuns importer = ImporterWithAdjustedResolutionRuns.disableAllIterationsExcept(MAX_ITERATIONS_FOR_ANNOTATION_TYPES_PROPERTY_NAME);
        return Stream.of(
                importer.importClass(MetaAnnotatedClass.class),
                importer.importClass(ClassWithMetaAnnotatedField.class).getField("metaAnnotatedField"),
                importer.importClass(ClassWithMetaAnnotatedMethod.class).getMethod("metaAnnotatedMethod"),
                importer.importClass(ClassWithMetaAnnotatedConstructor.class).getConstructor(),
                getOnlyElement(importer.importClass(ClassWithMetaAnnotatedConstructorParameter.class).getConstructor(String.class).getParameters()),
                getOnlyElement(importer.importClass(ClassWithMetaAnnotatedMethodParameter.class).getMethod("method", String.class).getParameters())
        );
    }

    @ParameterizedTest
    @MethodSource("elementsAnnotatedWithSomeAnnotation")
    void automatically_resolves_parameters_of_meta_annotations(HasAnnotations<?> annotatedWithSomeAnnotation) {
        JavaAnnotation<?> someAnnotation = annotatedWithSomeAnnotation
                .getAnnotationOfType(MetaAnnotatedAnnotation.class.getName());
        JavaAnnotation<?> metaAnnotationWithParameters = someAnnotation.getRawType()
                .getAnnotationOfType(MetaAnnotationWithParameters.class.getName());

        assertThatAnnotation(metaAnnotationWithParameters)
                .hasEnumProperty("someEnum", SomeAnnotationEnum.CONSTANT)
                .hasEnumProperty("someEnumDefault", SomeAnnotationEnum.VARIABLE)
                .hasAnnotationProperty("parameterAnnotation",
                        annotationProperty()
                                .withAnnotationType(ParameterAnnotation.class)
                                .withClassProperty("value", SomeAnnotationParameterType.class))
                .hasAnnotationProperty("parameterAnnotationDefault",
                        annotationProperty()
                                .withAnnotationType(ParameterAnnotation.class)
                                .withClassProperty("value", SomeAnnotationDefaultParameterType.class));

        JavaAnnotation<JavaClass> metaMetaMetaAnnotation = someAnnotation
                .getRawType().getAnnotationOfType(SomeMetaAnnotation.class.getName())
                .getRawType().getAnnotationOfType(SomeMetaMetaAnnotation.class.getName())
                .getRawType().getAnnotationOfType(SomeMetaMetaMetaAnnotationWithParameters.class.getName());

        assertThatAnnotation(metaMetaMetaAnnotation)
                .hasClassProperty("classParam", SomeMetaMetaMetaAnnotationClassParameter.class)
                .hasClassProperty("classParamDefault", String.class)
                .hasEnumProperty("enumParam", SomeMetaMetaMetaAnnotationEnumParameter.VALUE)
                .hasEnumProperty("enumParamDefault", SomeMetaMetaMetaAnnotationEnumParameter.CONSTANT)
                .hasAnnotationProperty("annotationParam",
                        annotationProperty()
                                .withAnnotationType(SomeMetaMetaMetaParameterAnnotation.class)
                                .withClassProperty("value", SomeMetaMetaMetaParameterAnnotationClassParameter.class))
                .hasAnnotationProperty("annotationParamDefault",
                        annotationProperty()
                                .withAnnotationType(SomeMetaMetaMetaParameterAnnotation.class));
    }

    @Test
    public void automatically_resolves_field_access_target_owners() {
        class Target {
            String field;
        }
        @SuppressWarnings({"unused", "ConstantConditions"})
        class Origin {
            Object resolvesFieldAccessOwner() {
                Target target = null;
                return target.field;
            }
        }

        JavaClass javaClass = ImporterWithAdjustedResolutionRuns.disableAllIterationsExcept(MAX_ITERATIONS_FOR_ACCESSES_TO_TYPES_PROPERTY_NAME)
                .importClass(Origin.class);
        JavaFieldAccess access = getOnlyElement(javaClass.getMethod("resolvesFieldAccessOwner").getFieldAccesses());

        assertThat(access.getTargetOwner()).isFullyImported(true);
    }

    @Test
    public void automatically_resolves_method_call_target_owners() {
        class Target {
            void method() {
            }
        }
        @SuppressWarnings({"unused", "ConstantConditions"})
        class Origin {
            void resolvesMethodCallTargetOwner() {
                Target target = null;
                target.method();
            }
        }

        JavaClass javaClass = ImporterWithAdjustedResolutionRuns.disableAllIterationsExcept(MAX_ITERATIONS_FOR_ACCESSES_TO_TYPES_PROPERTY_NAME)
                .importClass(Origin.class);
        JavaMethodCall call = getOnlyElement(getMethodCallsFromClassWithoutAutomaticNullCheck(javaClass));

        assertThat(call.getTargetOwner()).isFullyImported(true);
    }

    @Test
    public void automatically_resolves_method_reference_target_owners() {
        class Target {
            void method() {
            }
        }
        @SuppressWarnings({"unused", "ConstantConditions"})
        class Origin {
            Runnable resolvesMethodCallTargetOwner() {
                Target target = null;
                return target::method;
            }
        }

        JavaClass javaClass = ImporterWithAdjustedResolutionRuns.disableAllIterationsExcept(MAX_ITERATIONS_FOR_ACCESSES_TO_TYPES_PROPERTY_NAME)
                .importClass(Origin.class);
        JavaMethodReference reference = getOnlyElement(javaClass.getMethodReferencesFromSelf());

        assertThat(reference.getTargetOwner()).isFullyImported(true);
    }

    @Test
    public void automatically_resolves_constructor_call_target_owners() {
        class Target {
        }
        @SuppressWarnings("unused")
        class Origin {
            void resolvesConstructorCallTargetOwner() {
                new Target();
            }
        }

        JavaClass javaClass = ImporterWithAdjustedResolutionRuns.disableAllIterationsExcept(MAX_ITERATIONS_FOR_ACCESSES_TO_TYPES_PROPERTY_NAME)
                .importClass(Origin.class);
        JavaConstructorCall call = getOnlyElement(javaClass.getMethod("resolvesConstructorCallTargetOwner").getConstructorCallsFromSelf());

        assertThat(call.getTargetOwner()).isFullyImported(true);
    }

    private static class Data_automatically_resolves_constructor_reference_target_owners {
        static class Target {
        }
    }

    @Test
    public void automatically_resolves_constructor_reference_target_owners() {
        @SuppressWarnings("unused")
        class Origin {
            Supplier<?> resolvesConstructorReferenceTargetOwner() {
                return Data_automatically_resolves_constructor_reference_target_owners.Target::new;
            }
        }

        JavaClass javaClass = ImporterWithAdjustedResolutionRuns.disableAllIterationsExcept(MAX_ITERATIONS_FOR_ACCESSES_TO_TYPES_PROPERTY_NAME)
                .importClass(Origin.class);
        JavaConstructorReference reference = getOnlyElement(javaClass.getMethod("resolvesConstructorReferenceTargetOwner").getConstructorReferencesFromSelf());

        assertThat(reference.getTargetOwner()).isFullyImported(true);
    }

    @Test
    public void never_reports_stub_classes_as_fully_imported() {
        @SuppressWarnings("unused")
        class SomeClass {
            Serializable withStubType;
        }

        JavaClass javaClass = resetConfigurationAround(() -> {
            ArchConfiguration.get().setResolveMissingDependenciesFromClassPath(false);
            return new ClassFileImporter().importClass(SomeClass.class);
        });

        JavaClass stubType = javaClass.getField("withStubType").getRawType();

        // if we don't resolve the class from the classpath we don't know if it's an interface
        assertThat(stubType).isInterface(false);
        // then we also don't want to claim this class is fully imported, even though it went through the
        // resolution steps to complete the hierarchy, etc.
        assertThat(stubType).isFullyImported(false);
    }

    static List<Arguments> automatically_resolves_annotation_parameter_types() {
        @SomeAnnotationWithClassParameter(String.class)
        @SomeAnnotationWithAnnotationParameter(@SomeAnnotationWithClassParameter(File.class))
        @AnotherAnnotationWithAnnotationParameter(@SomeAnnotationWithAnnotationParameter(@SomeAnnotationWithClassParameter(Serializable.class)))
        class OnClass {
        }
        @SuppressWarnings("unused")
        class OnField {
            @SomeAnnotationWithClassParameter(String.class)
            @SomeAnnotationWithAnnotationParameter(@SomeAnnotationWithClassParameter(File.class))
            @AnotherAnnotationWithAnnotationParameter(@SomeAnnotationWithAnnotationParameter(@SomeAnnotationWithClassParameter(Serializable.class)))
            Object field;
        }
        @SuppressWarnings("unused")
        class OnMethod {
            @SomeAnnotationWithClassParameter(String.class)
            @SomeAnnotationWithAnnotationParameter(@SomeAnnotationWithClassParameter(File.class))
            @AnotherAnnotationWithAnnotationParameter(@SomeAnnotationWithAnnotationParameter(@SomeAnnotationWithClassParameter(Serializable.class)))
            void method() {
            }
        }
        class OnConstructor {
            @SomeAnnotationWithClassParameter(String.class)
            @SomeAnnotationWithAnnotationParameter(@SomeAnnotationWithClassParameter(File.class))
            @AnotherAnnotationWithAnnotationParameter(@SomeAnnotationWithAnnotationParameter(@SomeAnnotationWithClassParameter(Serializable.class)))
            OnConstructor() {
            }
        }
        class OnParameter {
            OnParameter(
                    @SomeAnnotationWithClassParameter(String.class)
                    @SomeAnnotationWithAnnotationParameter(@SomeAnnotationWithClassParameter(File.class))
                    @AnotherAnnotationWithAnnotationParameter(@SomeAnnotationWithAnnotationParameter(@SomeAnnotationWithClassParameter(Serializable.class))) Object parameter) {
            }
        }

        ImporterWithAdjustedResolutionRuns importer = ImporterWithAdjustedResolutionRuns.disableAllIterationsExcept(MAX_ITERATIONS_FOR_ANNOTATION_TYPES_PROPERTY_NAME);
        return ImmutableList.<Arguments>builder()
                .addAll(nestedAnnotationValueTestCases(importer.importClass(OnClass.class)))
                .addAll(nestedAnnotationValueTestCases(importer.importClass(OnField.class).getField("field")))
                .addAll(nestedAnnotationValueTestCases(importer.importClass(OnMethod.class).getMethod("method")))
                .addAll(nestedAnnotationValueTestCases(getOnlyElement(importer.importClass(OnConstructor.class).getConstructors())))
                .addAll(nestedAnnotationValueTestCases(getOnlyElement(importer.importClass(OnParameter.class).getConstructors()).getParameters().get(0)))
                .build();
    }

    private static List<Arguments> nestedAnnotationValueTestCases(HasAnnotations<?> hasAnnotations) {
        return ImmutableList.of(
                arguments(getNestedAnnotationClassValue(hasAnnotations, SomeAnnotationWithClassParameter.class), expect(String.class)),
                arguments(getNestedAnnotationClassValue(hasAnnotations, SomeAnnotationWithAnnotationParameter.class), expect(File.class)),
                arguments(getNestedAnnotationClassValue(hasAnnotations, AnotherAnnotationWithAnnotationParameter.class), expect(Serializable.class))
        );
    }

    private static JavaClass getNestedAnnotationClassValue(HasAnnotations<?> hasAnnotations, Class<?> annotationType) {
        Object value = hasAnnotations.getAnnotationOfType(annotationType.getName());
        while (!(value instanceof JavaClass)) {
            value = ((JavaAnnotation<?>) value).get("value").get();
        }
        return (JavaClass) value;
    }

    // just syntactic sugar to improve readability what is actual and what is expected
    private static Class<?> expect(Class<?> clazz) {
        return clazz;
    }

    @ParameterizedTest
    @MethodSource
    void automatically_resolves_annotation_parameter_types(JavaClass annotationValue, Class<?> expectedType) {
        assertThat(annotationValue).isFullyImported(true);
        assertThatType(annotationValue).matches(expectedType);
    }

    @Test
    public void automatically_resolves_class_objects() {
        @SuppressWarnings("unused")
        class Origin {
            Class<?> call() {
                return String.class;
            }
        }

        JavaClass javaClass = ImporterWithAdjustedResolutionRuns.disableAllIterationsExcept(MAX_ITERATIONS_FOR_ACCESSES_TO_TYPES_PROPERTY_NAME)
                .importClass(Origin.class);
        ReferencedClassObject classObject = getOnlyElement(javaClass.getReferencedClassObjects());

        assertThat(classObject.getRawType()).isFullyImported(true);
        assertThatType(classObject.getRawType()).matches(String.class);
    }

    @Test
    public void automatically_resolves_instanceof_check_targets() {
        @SuppressWarnings("unused")
        class Origin {
            boolean call(Object obj) {
                return obj instanceof String;
            }
        }

        JavaClass javaClass = ImporterWithAdjustedResolutionRuns.disableAllIterationsExcept(MAX_ITERATIONS_FOR_ACCESSES_TO_TYPES_PROPERTY_NAME)
                .importClass(Origin.class);
        InstanceofCheck instanceofCheck = getOnlyElement(javaClass.getInstanceofChecks());

        assertThat(instanceofCheck.getRawType()).isFullyImported(true);
        assertThatType(instanceofCheck.getRawType()).matches(String.class);
    }

    @Test
    public void automatically_resolves_types_of_throws_declarations() {
        @SuppressWarnings({"unused", "RedundantThrows"})
        class Origin {
            void call() throws InterruptedException {
            }
        }

        JavaClass javaClass = ImporterWithAdjustedResolutionRuns.disableAllIterationsExcept(MAX_ITERATIONS_FOR_MEMBER_TYPES_PROPERTY_NAME)
                .importClass(Origin.class);
        ThrowsDeclaration<?> throwsDeclaration = getOnlyElement(javaClass.getThrowsDeclarations());

        assertThat(throwsDeclaration.getRawType()).isFullyImported(true);
        assertThatType(throwsDeclaration.getRawType()).matches(InterruptedException.class);
    }

    @Test
    public void automatically_resolves_types_of_catch_clauses() {
        @SuppressWarnings("unused")
        class Origin {
            void call() {
                try {
                    System.out.println("some code");
                } catch (IllegalArgumentException e) {
                    System.out.println("caught");
                }
            }
        }

        JavaClass javaClass = ImporterWithAdjustedResolutionRuns.disableAllIterationsExcept(MAX_ITERATIONS_FOR_ACCESSES_TO_TYPES_PROPERTY_NAME)
                .importClass(Origin.class);
        TryCatchBlock tryCatchBlock = getOnlyElement(javaClass.getTryCatchBlocks());
        JavaClass caughtType = getOnlyElement(tryCatchBlock.getCaughtThrowables());

        assertThat(caughtType).as("caught type").isFullyImported(true);
        assertThatType(caughtType).matches(IllegalArgumentException.class);
    }

    @Test
    public void automatically_resolves_array_component_types() {
        @SuppressWarnings("unused")
        class Origin {
            String[] oneDim;

            File[][] twoDim;
        }

        JavaClass javaClass = new ClassFileImporter().importClass(Origin.class);

        JavaClass componentType = javaClass.getField("oneDim").getRawType().getComponentType();
        assertThat(componentType).isFullyImported(true);
        assertThatType(componentType).matches(String.class);

        componentType = javaClass.getField("twoDim").getRawType().getComponentType().getComponentType();
        assertThat(componentType).isFullyImported(true);
        assertThatType(componentType).matches(File.class);
    }

    @Test
    public void automatically_resolves_enclosing_classes() throws ClassNotFoundException {
        @SuppressWarnings("unused")
        class Outermost {
            class LessOuter {
                class LeastOuter {
                    void call() {
                        class LessInner {
                            class Innermost {
                            }
                        }
                    }
                }
            }
        }

        Class<?> lessInnerClass = Class.forName(Outermost.LessOuter.LeastOuter.class.getName() + "$1LessInner");
        JavaClass innermost = ImporterWithAdjustedResolutionRuns
                .disableAllIterationsExcept(MAX_ITERATIONS_FOR_ENCLOSING_TYPES_PROPERTY_NAME, MAX_ITERATIONS_FOR_ENCLOSING_TYPES_DEFAULT_VALUE)
                .importClass(Class.forName(lessInnerClass.getName() + "$Innermost"));

        JavaClass lessInner = innermost.getEnclosingClass().get();
        assertThat(lessInner).isFullyImported(true);
        assertThatType(lessInner).matches(lessInnerClass);

        JavaClass leastOuter = lessInner.getEnclosingClass().get();
        assertThat(leastOuter).isFullyImported(true);
        assertThatType(leastOuter).matches(Outermost.LessOuter.LeastOuter.class);

        JavaClass lessOuter = leastOuter.getEnclosingClass().get();
        assertThat(lessOuter).isFullyImported(true);
        assertThatType(lessOuter).matches(Outermost.LessOuter.class);

        JavaClass outermost = lessOuter.getEnclosingClass().get();
        assertThat(outermost).isFullyImported(true);
        assertThatType(outermost).matches(Outermost.class);
    }

    @Test
    public void automatically_resolves_packages() {
        JavaClass otherClass = new ClassFileImporter()
                .importClass(OtherClass.class);

        JavaPackage checkedClassPackageInfo = otherClass.getPackage();
        assertThat(checkedClassPackageInfo.getPackageInfo()).isNotNull();
        assertThat(checkedClassPackageInfo.getAnnotations()).hasSize(1);
        assertThat(checkedClassPackageInfo.isAnnotatedWith(SomeAnnotation.class)).isTrue();
    }

    @Test
    public void automatically_resolves_dependency_packages() {
        JavaClass checkedClass = ImporterWithAdjustedResolutionRuns
                .disableAllIterationsExcept(MAX_ITERATIONS_FOR_PACKAGE_INFO_PROPERTY_NAME, MAX_ITERATIONS_FOR_MEMBER_TYPES_PROPERTY_NAME)
                .importClass(ClassThatReferencesOtherClass.class);

        Optional<JavaField> firstField = checkedClass.getAllFields().stream().findFirst();
        assertThat(firstField).isPresent();
        JavaClass otherClass = firstField.get().getRawType();
        assertThat(otherClass).isFullyImported(true);

        JavaPackage otherClassPackageInfo = otherClass.getPackage();

        Assertions.assertThat(otherClassPackageInfo.getAnnotations()).hasSize(1);
        Assertions.assertThat(otherClassPackageInfo.isAnnotatedWith(SomeAnnotation.class)).isTrue();
    }

    static Stream<Arguments> automatically_resolves_generic_type_parameter_bounds() {
        @SuppressWarnings("unused")
        class TypeParameterOnClassWithClassBound<T extends String> {
        }
        @SuppressWarnings("unused")
        class TypeParameterOnClassWithInterfaceBound<T extends Serializable> {
        }
        @SuppressWarnings("unused")
        class TypeParameterOnMethodWithClassBound {
            <T extends String> void method() {
            }
        }
        @SuppressWarnings("unused")
        class TypeParameterOnMethodWithInterfaceBound {
            <T extends Serializable> void method() {
            }
        }
        @SuppressWarnings("unused")
        class TypeArgumentWithClassBoundOnField {
            List<? extends String> field;
        }
        @SuppressWarnings("unused")
        class TypeArgumentWithInterfaceBoundOnField {
            List<? extends Serializable> field;
        }
        @SuppressWarnings("unused")
        class TypeArgumentWithClassBoundOnMethod {
            void method(List<? extends String> param) {
            }
        }
        @SuppressWarnings("unused")
        class TypeArgumentWithInterfaceBoundOnMethod {
            void method(List<? extends Serializable> param) {
            }
        }
        @SuppressWarnings("unused")
        class TypeArgumentWithClassBoundOnConstructor {
            TypeArgumentWithClassBoundOnConstructor(List<? extends String> param) {
            }
        }
        @SuppressWarnings("unused")
        class TypeArgumentWithInterfaceBoundOnConstructor {
            TypeArgumentWithInterfaceBoundOnConstructor(List<? extends Serializable> param) {
            }
        }

        return Stream.of(
                arguments(importFirstTypeParameterClassBound(TypeParameterOnClassWithClassBound.class), String.class),
                arguments(importFirstTypeParameterClassBound(TypeParameterOnClassWithInterfaceBound.class), Serializable.class),
                arguments(importFirstTypeParameterMethodBound(TypeParameterOnMethodWithClassBound.class), String.class),
                arguments(importFirstTypeParameterMethodBound(TypeParameterOnMethodWithInterfaceBound.class), Serializable.class),
                arguments(importFirstTypeArgumentFieldBound(TypeArgumentWithClassBoundOnField.class), String.class),
                arguments(importFirstTypeArgumentFieldBound(TypeArgumentWithInterfaceBoundOnField.class), Serializable.class),
                arguments(importFirstTypeArgumentMethodParameterBound(TypeArgumentWithClassBoundOnMethod.class), String.class),
                arguments(importFirstTypeArgumentMethodParameterBound(TypeArgumentWithInterfaceBoundOnMethod.class), Serializable.class),
                arguments(importFirstTypeArgumentConstructorParameterBound(TypeArgumentWithClassBoundOnConstructor.class), String.class),
                arguments(importFirstTypeArgumentConstructorParameterBound(TypeArgumentWithInterfaceBoundOnConstructor.class), Serializable.class)
        );
    }

    @ParameterizedTest
    @MethodSource
    void automatically_resolves_generic_type_parameter_bounds(JavaClass bound, Class<String> expectedType) {
        assertThat(bound).isFullyImported(true);
        assertThatType(bound).matches(expectedType);
    }

    static Stream<Arguments> automatically_resolves_parameterized_generic_type_bounds() {
        @SuppressWarnings("unused")
        class InterfaceTypeParameterBoundsOnClass<T extends List<? extends Map<?, ? super Serializable>>> {
        }
        @SuppressWarnings("unused")
        class ClassTypeParameterBoundsOnClass<T extends ArrayList<? extends HashMap<?, ? super String>>> {
        }
        @SuppressWarnings("unused")
        class InterfaceTypeParameterBoundsOnMethod {
            <T extends List<? extends Map<?, ? super Serializable>>> void method() {
            }
        }
        @SuppressWarnings("unused")
        class ClassTypeParameterBoundsOnMethod {
            <T extends ArrayList<? extends HashMap<?, ? super String>>> void method() {
            }
        }
        @SuppressWarnings("unused")
        class InterfaceTypeArgumentBoundsOnField {
            List<? extends List<? extends Map<?, ? super Serializable>>> field;
        }
        @SuppressWarnings("unused")
        class ClassTypeArgumentBoundsOnField {
            ArrayList<? extends ArrayList<? extends HashMap<?, ? super String>>> field;
        }
        @SuppressWarnings("unused")
        class InterfaceTypeArgumentBoundsOnMethod {
            void method(List<? extends List<? extends Map<?, ? super Serializable>>> param) {
            }
        }
        @SuppressWarnings("unused")
        class ClassTypeArgumentBoundsOnMethod {
            void method(ArrayList<? extends ArrayList<? extends HashMap<?, ? super String>>> param) {
            }
        }
        @SuppressWarnings("unused")
        class InterfaceTypeArgumentBoundsOnConstructor {
            InterfaceTypeArgumentBoundsOnConstructor(List<? extends List<? extends Map<?, ? super Serializable>>> param) {
            }
        }
        @SuppressWarnings("unused")
        class ClassTypeArgumentBoundsOnConstructor {
            ClassTypeArgumentBoundsOnConstructor(ArrayList<? extends ArrayList<? extends HashMap<?, ? super String>>> param) {
            }
        }

        return Stream.of(
                arguments(importFirstTypeParameterClassBound(InterfaceTypeParameterBoundsOnClass.class), List.class, Map.class, Serializable.class),
                arguments(importFirstTypeParameterClassBound(ClassTypeParameterBoundsOnClass.class), ArrayList.class, HashMap.class, String.class),
                arguments(importFirstTypeParameterMethodBound(InterfaceTypeParameterBoundsOnMethod.class), List.class, Map.class, Serializable.class),
                arguments(importFirstTypeParameterMethodBound(ClassTypeParameterBoundsOnMethod.class), ArrayList.class, HashMap.class, String.class),
                arguments(importFirstTypeArgumentFieldBound(InterfaceTypeArgumentBoundsOnField.class), List.class, Map.class, Serializable.class),
                arguments(importFirstTypeArgumentFieldBound(ClassTypeArgumentBoundsOnField.class), ArrayList.class, HashMap.class, String.class),
                arguments(importFirstTypeArgumentMethodParameterBound(InterfaceTypeArgumentBoundsOnMethod.class), List.class, Map.class, Serializable.class),
                arguments(importFirstTypeArgumentMethodParameterBound(ClassTypeArgumentBoundsOnMethod.class), ArrayList.class, HashMap.class, String.class),
                arguments(importFirstTypeArgumentConstructorParameterBound(InterfaceTypeArgumentBoundsOnConstructor.class), List.class, Map.class, Serializable.class),
                arguments(importFirstTypeArgumentConstructorParameterBound(ClassTypeArgumentBoundsOnConstructor.class), ArrayList.class, HashMap.class, String.class)
        );
    }

    @ParameterizedTest
    @MethodSource
    void automatically_resolves_parameterized_generic_type_bounds(
            JavaParameterizedType actual1stLevel,
            Class<?> expected1stLevel, Class<?> expected2ndLevel, Class<?> expected3rdLevel
    ) {
        assertThat(actual1stLevel.toErasure()).isFullyImported(true);
        assertThatType(actual1stLevel.toErasure()).matches(expected1stLevel);

        JavaParameterizedType actual2ndLevel = (JavaParameterizedType) getOnlyElement(((JavaWildcardType) getOnlyElement(actual1stLevel.getActualTypeArguments())).getUpperBounds());

        assertThat(actual2ndLevel.toErasure()).isFullyImported(true);
        assertThatType(actual2ndLevel.toErasure()).matches(expected2ndLevel);

        JavaClass actual3rdLevel = (JavaClass) getOnlyElement(((JavaWildcardType) actual2ndLevel.getActualTypeArguments().get(1)).getLowerBounds());

        assertThat(actual3rdLevel.toErasure()).isFullyImported(true);
        assertThatType(actual3rdLevel.toErasure()).matches(expected3rdLevel);
    }

    private static JavaType importFirstTypeParameterClassBound(Class<?> clazz) {
        JavaClass javaClass = ImporterWithAdjustedResolutionRuns
                .disableAllIterationsExcept(MAX_ITERATIONS_FOR_GENERIC_SIGNATURE_TYPES_PROPERTY_NAME, MAX_ITERATIONS_FOR_GENERIC_SIGNATURE_TYPES_DEFAULT_VALUE)
                .importClass(clazz);
        return getOnlyElement(getOnlyElement(javaClass.getTypeParameters()).getBounds());
    }

    private static JavaType importFirstTypeParameterMethodBound(Class<?> clazz) {
        JavaClass javaClass = ImporterWithAdjustedResolutionRuns
                .disableAllIterationsExcept(MAX_ITERATIONS_FOR_GENERIC_SIGNATURE_TYPES_PROPERTY_NAME, MAX_ITERATIONS_FOR_GENERIC_SIGNATURE_TYPES_DEFAULT_VALUE)
                .importClass(clazz);
        return getOnlyElement(getOnlyElement(javaClass.getMethod("method").getTypeParameters()).getBounds());
    }

    private static JavaType importFirstTypeArgumentFieldBound(Class<?> clazz) {
        JavaClass javaClass = ImporterWithAdjustedResolutionRuns
                .disableAllIterationsExcept(MAX_ITERATIONS_FOR_GENERIC_SIGNATURE_TYPES_PROPERTY_NAME, MAX_ITERATIONS_FOR_GENERIC_SIGNATURE_TYPES_DEFAULT_VALUE)
                .importClass(clazz);
        return getFirstTypeArgumentUpperBound(javaClass.getField("field").getType());
    }

    private static JavaType importFirstTypeArgumentMethodParameterBound(Class<?> clazz) {
        JavaClass javaClass = ImporterWithAdjustedResolutionRuns
                .disableAllIterationsExcept(MAX_ITERATIONS_FOR_GENERIC_SIGNATURE_TYPES_PROPERTY_NAME, MAX_ITERATIONS_FOR_GENERIC_SIGNATURE_TYPES_DEFAULT_VALUE)
                .importClass(clazz);
        JavaMethod method = getOnlyElement(javaClass.getMethods());
        return getFirstTypeArgumentUpperBound(method.getParameterTypes().get(0));
    }

    private static JavaType importFirstTypeArgumentConstructorParameterBound(Class<?> clazz) {
        JavaClass javaClass = ImporterWithAdjustedResolutionRuns
                .disableAllIterationsExcept(MAX_ITERATIONS_FOR_GENERIC_SIGNATURE_TYPES_PROPERTY_NAME, MAX_ITERATIONS_FOR_GENERIC_SIGNATURE_TYPES_DEFAULT_VALUE)
                .importClass(clazz);
        JavaConstructor constructor = getOnlyElement(javaClass.getConstructors());
        return getFirstTypeArgumentUpperBound(constructor.getParameterTypes().get(0));
    }

    private static JavaType getFirstTypeArgumentUpperBound(JavaType type) {
        JavaParameterizedType parameterizedType = (JavaParameterizedType) type;
        JavaWildcardType firstTypeArgument = (JavaWildcardType) parameterizedType.getActualTypeArguments().get(0);
        return firstTypeArgument.getUpperBounds().get(0);
    }

    @MetaAnnotatedAnnotation
    private static class MetaAnnotatedClass {
    }

    @SuppressWarnings("unused")
    private @interface MetaAnnotationWithParameters {
        SomeAnnotationEnum someEnum();

        SomeAnnotationEnum someEnumDefault() default SomeAnnotationEnum.VARIABLE;

        ParameterAnnotation parameterAnnotation();

        ParameterAnnotation parameterAnnotationDefault() default @ParameterAnnotation(SomeAnnotationDefaultParameterType.class);
    }

    private @interface SomeMetaMetaMetaAnnotationWithParameters {
        Class<?> classParam();

        Class<?> classParamDefault() default String.class;

        SomeMetaMetaMetaAnnotationEnumParameter enumParam();

        SomeMetaMetaMetaAnnotationEnumParameter enumParamDefault() default SomeMetaMetaMetaAnnotationEnumParameter.CONSTANT;

        SomeMetaMetaMetaParameterAnnotation annotationParam();

        SomeMetaMetaMetaParameterAnnotation annotationParamDefault() default @SomeMetaMetaMetaParameterAnnotation(Boolean.class);
    }

    @SomeMetaMetaMetaAnnotationWithParameters(
            classParam = SomeMetaMetaMetaAnnotationClassParameter.class,
            enumParam = SomeMetaMetaMetaAnnotationEnumParameter.VALUE,
            annotationParam = @SomeMetaMetaMetaParameterAnnotation(SomeMetaMetaMetaParameterAnnotationClassParameter.class)
    )
    private @interface SomeMetaMetaAnnotation {
    }

    @SomeMetaMetaAnnotation
    private @interface SomeMetaAnnotation {
    }

    @MetaAnnotationWithParameters(
            someEnum = SomeAnnotationEnum.CONSTANT,
            parameterAnnotation = @ParameterAnnotation(SomeAnnotationParameterType.class)
    )
    @SomeMetaAnnotation
    private @interface MetaAnnotatedAnnotation {
    }

    private enum SomeAnnotationEnum {
        CONSTANT,
        VARIABLE
    }

    private static class SomeAnnotationDefaultParameterType {
    }

    private @interface ParameterAnnotation {
        Class<?> value();
    }

    private static class SomeAnnotationParameterType {
    }

    @SuppressWarnings("unused")
    private static class ClassWithMetaAnnotatedField {
        @MetaAnnotatedAnnotation
        int metaAnnotatedField;
    }

    @SuppressWarnings("unused")
    private static class ClassWithMetaAnnotatedMethod {
        @MetaAnnotatedAnnotation
        void metaAnnotatedMethod() {
        }
    }

    private static class ClassWithMetaAnnotatedConstructor {
        @MetaAnnotatedAnnotation
        ClassWithMetaAnnotatedConstructor() {
        }
    }

    @SuppressWarnings("unused")
    private static class ClassWithMetaAnnotatedConstructorParameter {
        ClassWithMetaAnnotatedConstructorParameter(@MetaAnnotatedAnnotation String param) {
        }
    }

    @SuppressWarnings("unused")
    private static class ClassWithMetaAnnotatedMethodParameter {
        void method(@MetaAnnotatedAnnotation String param) {
        }
    }

    private static class SomeMetaMetaMetaAnnotationClassParameter {
    }

    private enum SomeMetaMetaMetaAnnotationEnumParameter {
        VALUE,
        CONSTANT
    }

    private @interface SomeMetaMetaMetaParameterAnnotation {
        Class<?> value();
    }

    private static class SomeMetaMetaMetaParameterAnnotationClassParameter {
    }
}
