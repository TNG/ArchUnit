package com.tngtech.archunit.core.importer;

import java.util.ArrayList;
import java.util.List;

import com.google.common.collect.ImmutableMap;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.domain.JavaMethod;
import com.tngtech.archunit.core.domain.JavaParameterizedType;
import com.tngtech.archunit.core.domain.JavaTypeVariable;
import org.junit.jupiter.api.Test;

import static com.google.common.collect.Iterables.getOnlyElement;
import static com.tngtech.archunit.testutil.Assertions.assertThat;
import static com.tngtech.archunit.testutil.Assertions.assertThatTypeVariable;
import static com.tngtech.archunit.testutil.Assertions.assertThatTypes;

class ClassFileImporterShadowedTypeVariableBoundsTest {

    @Test
    void resolves_type_argument_of_generic_superclass_to_innermost_bound() {
        JavaClasses classes = new ClassFileImporter().importClasses(
                C0.class,
                C0.C1.class,
                C0.C1.C2.class,
                C0.C1.C2.C3.class,
                C0.C1.C2.C3.C4.class,
                C0.C1.C2.C3.C4.C5.class,
                C0.C1.C2.C3.C4.C5.C6.class,
                C0.C1.C2.C3.C4.C5.C6.C7.class,
                C0.C1.C2.C3.C4.C5.C6.C7.C8.class,
                C0.C1.C2.C3.C4.C5.C6.C7.C8.C9.class);

        ImmutableMap.of( // nested class -> expected bound
                C0.class, Bound0.class,
                C0.C1.class, Bound1.class,
                C0.C1.C2.class, Bound2.class,
                C0.C1.C2.C3.class, Bound3.class,
                C0.C1.C2.C3.C4.class, Bound4.class,
                C0.C1.C2.C3.C4.C5.class, Bound5.class,
                C0.C1.C2.C3.C4.C5.C6.class, Bound6.class,
                C0.C1.C2.C3.C4.C5.C6.C7.class, Bound7.class,
                C0.C1.C2.C3.C4.C5.C6.C7.C8.class, Bound8.class,
                C0.C1.C2.C3.C4.C5.C6.C7.C8.C9.class, Bound9.class
        ).forEach((nestedClass, expectedBound) -> {
            JavaClass javaClass = classes.get(nestedClass);

            assertThatTypes(javaClass.getSuperclass().get().getAllInvolvedRawTypes())
                    .as("raw types involved in superclass of %s", nestedClass.getSimpleName())
                    .matchInAnyOrder(ArrayList.class, expectedBound);
        });
    }

    @Test
    void resolves_field_and_method_signature_of_inner_class_to_innermost_bound() {
        JavaClasses classes = new ClassFileImporter().importClasses(
                Outer.class,
                Outer.Mid.class,
                Outer.Mid.Inner.class);

        JavaClass inner = classes.get(Outer.Mid.Inner.class);
        assertThatTypes(inner.getField("field").getAllInvolvedRawTypes())
                .as("field of Inner")
                .matchInAnyOrder(ArrayList.class, Bound1.class);
        assertThatTypes(inner.getMethod("method", List.class).getAllInvolvedRawTypes())
                .as("method of Inner")
                .matchInAnyOrder(ArrayList.class, List.class, Bound1.class);
    }

    @Test
    void resolves_field_and_method_signature_of_inner_class_to_type_variable_of_innermost_declaration() {
        JavaClasses classes = new ClassFileImporter().importClasses(
                Outer.class,
                Outer.Mid.class,
                Outer.Mid.Inner.class);

        JavaTypeVariable<?> midT = getOnlyElement(classes.get(Outer.Mid.class).getTypeParameters());
        assertThatTypeVariable(midT).hasBoundsMatching(Bound1.class);

        JavaParameterizedType fieldType = (JavaParameterizedType) classes.get(Outer.Mid.Inner.class).getField("field").getType();
        assertThat(fieldType.getActualTypeArguments()).containsOnly(midT);

        JavaMethod method = classes.get(Outer.Mid.Inner.class).getMethod("method", List.class);

        JavaParameterizedType returnType = (JavaParameterizedType) method.getReturnType();
        assertThat(returnType.getActualTypeArguments()).containsOnly(midT);

        JavaParameterizedType parameterType = (JavaParameterizedType) getOnlyElement(method.getParameterTypes());
        JavaTypeVariable<?> g = (JavaTypeVariable<?>) getOnlyElement(parameterType.getActualTypeArguments());
        assertThat(g.getUpperBounds()).containsOnly(midT);
    }

    @Test
    void resolves_shadowed_type_variable_in_own_bound_of_class_to_the_own_declaration() {
        JavaClasses classes = new ClassFileImporter().importClasses(
                ShadowingOuter.class,
                ShadowingOuter.Inner.class);

        JavaClass inner = classes.get(ShadowingOuter.Inner.class);
        JavaTypeVariable<?> typeVariable = getOnlyElement(inner.getTypeParameters());
        JavaParameterizedType upperBound = (JavaParameterizedType) getOnlyElement(typeVariable.getUpperBounds());

        assertThat(upperBound.getActualTypeArguments()).containsOnly(typeVariable);
    }

    @Test
    void resolves_shadowed_type_variable_in_own_bound_of_method_to_the_own_declaration() {
        JavaClasses classes = new ClassFileImporter().importClasses(
                MethodShadowingOuter.class,
                MethodShadowingOuter.Inner.class);

        JavaMethod method = classes.get(MethodShadowingOuter.Inner.class).getMethod("method");
        JavaTypeVariable<?> typeVariable = getOnlyElement(method.getTypeParameters());
        JavaParameterizedType upperBound = (JavaParameterizedType) getOnlyElement(typeVariable.getUpperBounds());

        assertThat(upperBound.getActualTypeArguments()).containsOnly(typeVariable);
    }

    @Test
    void resolves_shadowed_type_variable_of_local_class_to_enclosing_code_unit_instead_of_enclosing_class() throws ClassNotFoundException {
        Class<?> localClass = Class.forName(LocalClassHost.class.getName() + "$1Local");
        JavaClasses classes = new ClassFileImporter().importClasses(LocalClassHost.class, localClass);

        JavaTypeVariable<?> methodT = getOnlyElement(classes.get(LocalClassHost.class).getMethod("methodWithLocalClass").getTypeParameters());

        JavaParameterizedType fieldType = (JavaParameterizedType) classes.get(localClass).getField("field").getType();

        assertThat(fieldType.getActualTypeArguments()).containsOnly(methodT);
    }

    static class Bound0 {
    }

    static class Bound1 {
    }

    static class Bound2 {
    }

    static class Bound3 {
    }

    static class Bound4 {
    }

    static class Bound5 {
    }

    static class Bound6 {
    }

    static class Bound7 {
    }

    static class Bound8 {
    }

    static class Bound9 {
    }

    static class C0<T extends Bound0> extends ArrayList<T> {
        static class C1<T extends Bound1> extends ArrayList<T> {
            static class C2<T extends Bound2> extends ArrayList<T> {
                static class C3<T extends Bound3> extends ArrayList<T> {
                    static class C4<T extends Bound4> extends ArrayList<T> {
                        static class C5<T extends Bound5> extends ArrayList<T> {
                            static class C6<T extends Bound6> extends ArrayList<T> {
                                static class C7<T extends Bound7> extends ArrayList<T> {
                                    static class C8<T extends Bound8> extends ArrayList<T> {
                                        static class C9<T extends Bound9> extends ArrayList<T> {
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    static class Outer<T extends Bound0> {
        class Mid<T extends Bound1> {
            class Inner {
                @SuppressWarnings("unused")
                ArrayList<T> field;

                @SuppressWarnings("unused")
                <G extends T> ArrayList<T> method(List<G> value) {
                    return null;
                }
            }
        }
    }

    static class ShadowingOuter<T extends Bound0> {
        class Inner<T extends List<T>> {
        }
    }

    static class MethodShadowingOuter<T extends Bound0> {
        class Inner {
            @SuppressWarnings("unused")
            <T extends List<T>> ArrayList<T> method() {
                return null;
            }
        }
    }

    static class LocalClassHost<T extends Bound0> {
        @SuppressWarnings("unused")
        <T extends Bound1> void methodWithLocalClass() {
            @SuppressWarnings("unused")
            class Local {
                @SuppressWarnings("unused")
                ArrayList<T> field;
            }
        }
    }
}
