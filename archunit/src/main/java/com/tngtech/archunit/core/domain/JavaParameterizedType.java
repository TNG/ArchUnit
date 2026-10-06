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
package com.tngtech.archunit.core.domain;

import java.lang.reflect.ParameterizedType;
import java.util.List;
import java.util.Optional;

import com.tngtech.archunit.PublicAPI;

import static com.tngtech.archunit.PublicAPI.Usage.ACCESS;

/**
 * A {@link JavaParameterizedType} represents a concrete parameterization of a generic type.
 * Consider the generic type {@code List<T>}, then {@code List<String>} would be a parameterized type
 * where the concrete type {@code java.lang.String} has been assigned to the type variable {@code T}.
 * The concrete type {@code java.lang.String} is then an "actual type argument" of this {@link JavaParameterizedType}
 * (see {@link JavaParameterizedType#getActualTypeArguments()}).
 */
@PublicAPI(usage = ACCESS)
public interface JavaParameterizedType extends JavaType {
    /**
     * @return The actual type arguments of this parameterized type (compare {@link JavaParameterizedType}).
     */
    @PublicAPI(usage = ACCESS)
    List<JavaType> getActualTypeArguments();

    @Override
    default void traverseSignature(SignatureVisitor visitor) {
        SignatureTraversal.from(visitor).visitParameterizedType(this);
    }

    /**
     * Returns the enclosing type of this type, if its erasure is a member class,
     * otherwise {@link Optional#empty()}.<br><br>
     * Take for example
     * <pre><code>
     * class OuterClass<T> {
     *     class InnerClass {
     *     }
     *     static class StaticClass<S> {
     *     }
     *
     *     OuterClass<String>.InnerClass field1;
     *     StaticClass<String> field2;
     *     List<String> field3;
     * }
     * </code></pre>
     * Then <ul>
     *     <li>{@code field1.getType().}{@link #getEnclosingType()} would return {@code Optional.of(OuterClass<String>)}</li>
     *     <li>{@code field2.getType().}{@link #getEnclosingType()} would return {@code Optional.of(OuterClass)}</li>
     *     <li>{@code field3.getType().}{@link #getEnclosingType()} would return {@link Optional#empty()}</li>
     * </ul>
     *
     * Note that nested non-member classes ( = local and anonymous classes) never have an enclosing type,
     * because they can't be written as {@code Outer.Inner} even though {@link JavaClass#getEnclosingClass()} returns a class for them.
     *
     * @see ParameterizedType#getOwnerType()
     */
    @PublicAPI(usage = ACCESS)
    Optional<JavaType> getEnclosingType();
}
