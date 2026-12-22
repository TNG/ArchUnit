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
package com.tngtech.archunit.library.dependencies;

import java.util.Map;

import com.google.common.collect.ImmutableMap;
import com.tngtech.archunit.PublicAPI;
import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClass;

import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;
import static com.tngtech.archunit.PublicAPI.Usage.ACCESS;
import static java.util.stream.Collectors.joining;

/**
 * A {@link SliceAssignment} where each {@link Slice} is defined by a name and a {@link DescribedPredicate}
 * on {@link JavaClass}, the same way a layer is defined in a
 * {@link com.tngtech.archunit.library.Architectures#layeredArchitecture() layered architecture}.
 * This allows to reuse the same predicates for slices and layers. E.g.
 * <pre><code>
 * {@link SlicesRuleDefinition#slices() slices()}.{@link SlicesRuleDefinition.Creator#assignedFrom(SliceAssignment) assignedFrom(}
 *         {@link #slice(String, DescribedPredicate) slice("Aggregate", resideInAPackage("..domain.aggregate.."))}
 *                 .{@link #andSlice(String, DescribedPredicate) andSlice("Service", resideInAPackage("..domain.service.."))})
 *     .should().notDependOnEachOther()
 * </code></pre>
 * Each slice is identified by its name, i.e. {@code $1} in {@link Slices#namingSlices(String)} refers to the name
 * and the default description of a slice is {@code "Slice <name>"}.<br>
 * Slices are evaluated in the order they were added. A {@link JavaClass} belongs to the first slice whose predicate
 * it matches. A {@link JavaClass} that matches no predicate is ignored.
 */
@PublicAPI(usage = ACCESS)
public final class PredicateSliceAssignment implements SliceAssignment {
    private final Map<String, DescribedPredicate<? super JavaClass>> predicatesBySliceName;

    private PredicateSliceAssignment(Map<String, DescribedPredicate<? super JavaClass>> predicatesBySliceName) {
        this.predicatesBySliceName = predicatesBySliceName;
    }

    /**
     * @param name The name of the slice, used as its {@link SliceIdentifier}
     * @param predicate The predicate that defines which {@link JavaClass classes} belong to the slice
     * @return A {@link SliceAssignment} with one slice, to which further slices can be added via
     * {@link #andSlice(String, DescribedPredicate)}
     */
    @PublicAPI(usage = ACCESS)
    public static PredicateSliceAssignment slice(String name, DescribedPredicate<? super JavaClass> predicate) {
        return new PredicateSliceAssignment(ImmutableMap.of()).andSlice(name, predicate);
    }

    /**
     * @param name The name of the slice, used as its {@link SliceIdentifier}. Must differ from the names of all slices added before.
     * @param predicate The predicate that defines which {@link JavaClass classes} belong to the slice
     * @return A <b>new</b> {@link SliceAssignment} with the slices of this assignment and the additional slice
     */
    @PublicAPI(usage = ACCESS)
    public PredicateSliceAssignment andSlice(String name, DescribedPredicate<? super JavaClass> predicate) {
        checkNotNull(name, "Slice name must not be null");
        checkArgument(!name.trim().isEmpty(), "Slice name must not be empty");
        checkNotNull(predicate, "Predicate of slice '%s' must not be null", name);
        checkArgument(!predicatesBySliceName.containsKey(name), "Slice '%s' is already defined", name);

        return new PredicateSliceAssignment(ImmutableMap.<String, DescribedPredicate<? super JavaClass>>builder()
                .putAll(predicatesBySliceName)
                .put(name, predicate)
                .build());
    }

    @Override
    public SliceIdentifier getIdentifierOf(JavaClass javaClass) {
        return predicatesBySliceName.entrySet().stream()
                .filter(sliceDefinition -> sliceDefinition.getValue().test(javaClass))
                .findFirst()
                .map(sliceDefinition -> SliceIdentifier.of(sliceDefinition.getKey()))
                .orElseGet(SliceIdentifier::ignore);
    }

    @Override
    public String getDescription() {
        return predicatesBySliceName.entrySet().stream()
                .map(sliceDefinition -> "'" + sliceDefinition.getKey() + "' defined by " + sliceDefinition.getValue().getDescription())
                .collect(joining(", "));
    }
}
