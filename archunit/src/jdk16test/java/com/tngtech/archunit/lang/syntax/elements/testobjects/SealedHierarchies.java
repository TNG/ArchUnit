package com.tngtech.archunit.lang.syntax.elements.testobjects;

import java.net.URI;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.Location;

import static java.util.Collections.singletonList;

@SuppressWarnings("unused")
public class SealedHierarchies {

    public sealed interface SealedPermittingOnlyRecords permits RecordA, RecordB {
    }

    public record RecordA() implements SealedPermittingOnlyRecords {
    }

    public record RecordB() implements SealedPermittingOnlyRecords {
    }

    public sealed interface SealedPermittingRecordAndNonRecord permits RecordC, NonSealedSubclass {
    }

    public record RecordC() implements SealedPermittingRecordAndNonRecord {
    }

    public static non-sealed class NonSealedSubclass implements SealedPermittingRecordAndNonRecord {
    }

    public static sealed class SealedPermittingNoRecord permits FinalSubclass, SealedSubclass {
    }

    public static final class FinalSubclass extends SealedPermittingNoRecord {
    }

    /**
     * Permits {@link TransitivelyPermittedSubclass}, which is not evaluated for {@link SealedPermittingNoRecord},
     * since only the direct permitted subclasses are considered.
     */
    public static sealed class SealedSubclass extends SealedPermittingNoRecord permits TransitivelyPermittedSubclass {
    }

    public static final class TransitivelyPermittedSubclass extends SealedSubclass {
    }

    public static final class FinalClass {
    }

    public static class RegularClass {
    }

    public interface RegularInterface {
    }

    /**
     * A record implementing {@link RegularInterface}, which is not considered,
     * because {@link RegularInterface} does not explicitly permit it via {@code sealed ... permits ...}.
     */
    public record RecordImplementingRegularInterface() implements RegularInterface {
    }

    /**
     * Final in the bytecode, i.e. no permitted subclasses.
     */
    public enum PlainEnum {
        A, B
    }

    /**
     * Compiled with Java 17 or newer, this enum is sealed in the bytecode and permits the anonymous classes of the constant bodies.
     */
    public enum EnumWithConstantBodies {
        A {
        },
        B {
        }
    }

    /**
     * Compiled with Java 17 or newer, this enum is sealed in the bytecode and only permits the anonymous class of {@code A}.
     */
    public enum EnumWithSomeConstantBodies {
        A {
        },
        B
    }

    public static class AccessTarget {
    }

    public static sealed class SealedAccessingTarget permits FinalSubclassOfSealedAccessingTarget {
        void call() {
            new AccessTarget();
        }
    }

    public static final class FinalSubclassOfSealedAccessingTarget extends SealedAccessingTarget {
    }

    public static class RegularClassAccessingTarget {
        void call() {
            new AccessTarget();
        }
    }

    public static class RegularClassAccessingSealedClass {
        void call() {
            new SealedAccessingTarget();
        }
    }

    /**
     * Imports the class file of
     * <pre><code>
     * public enum EnumWithConstantBodiesCompiledForJava8 {
     *     A {
     *     },
     *     B {
     *     }
     * }
     * </code></pre>
     * compiled via {@code javac --release 8}. In contrast to {@link EnumWithConstantBodies} this enum is neither final nor sealed in the
     * bytecode, because the {@code PermittedSubclasses} attribute only exists since Java 17.
     * We cannot compile this from source within the test source sets, since the target version depends on the configured test JDK.
     */
    public static JavaClasses importEnumWithConstantBodiesCompiledForJava8() {
        return importClassFileResource("EnumWithConstantBodiesCompiledForJava8.class");
    }

    /**
     * Imports a sealed class without any permitted subclasses, which cannot be compiled from source,
     * compare {@code ClassFileImporterSealedTest.empty_permitted_subclasses_are_currently_not_recognized_by_ArchUnit()}.
     * ArchUnit currently cannot recognize such a class as sealed and thus considers it neither sealed nor final.
     */
    public static JavaClasses importSealedClassWithEmptyPermittedSubclasses() {
        return importClassFileResource("/com/tngtech/archunit/core/importer/EmptyPermittedSubclasses.class");
    }

    private static JavaClasses importClassFileResource(String resourceName) {
        try {
            URI uri = SealedHierarchies.class.getResource(resourceName).toURI();
            return new ClassFileImporter().importLocations(singletonList(Location.of(uri)));
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
