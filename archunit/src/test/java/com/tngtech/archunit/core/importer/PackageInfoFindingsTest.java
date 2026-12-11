package com.tngtech.archunit.core.importer;

import java.util.Optional;

import com.tngtech.archunit.ArchConfiguration;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.domain.JavaPackage;
import com.tngtech.archunit.core.domain.packageexamples.annotated.PackageLevelAnnotation;
import com.tngtech.archunit.core.domain.packageexamples.annotated.WithinAnnotatedPackage;
import com.tngtech.archunit.core.domain.packageexamples.first.First1;
import com.tngtech.archunit.core.domain.properties.HasAnnotations;
import com.tngtech.archunit.core.importer.testexamples.OtherClass;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.core.importer.DependencyResolutionProcess.MAX_ITERATIONS_FOR_MEMBER_TYPES_PROPERTY_NAME;
import static org.assertj.core.api.Assertions.assertThat;


class PackageInfoFindingsTest {

    private static final String MAX_ITERATIONS_FOR_PACKAGE_INFO = "import.dependencyResolutionProcess.maxIterationsForPackageInfo";

    @AfterEach
    void resetConfiguration() {
        ArchConfiguration.get().reset();
    }

    @Test
    void finding1_package_without_package_info_has_no_phantom_stub() {
        JavaClass first1 = new ClassFileImporter().importClass(First1.class);
        JavaPackage firstPackage = first1.getPackage();
        assertThat(firstPackage.getClasses()).extracting(JavaClass::getName).doesNotContain(first1.getPackage().getName() + ".package-info");
        assertThat(firstPackage.tryGetPackageInfo()).isEmpty();
    }

    @Test
    void finding2a_maxIterations_for_package_info_zero_disables_resolution() {
        ArchConfiguration.get().setProperty(MAX_ITERATIONS_FOR_PACKAGE_INFO, "0");
        JavaClass withinAnnotatedPackage = new ClassFileImporter().importClass(WithinAnnotatedPackage.class);
        assertThat(withinAnnotatedPackage.getPackage().tryGetPackageInfo()).isEmpty();
    }

    @Test
    void finding2b_resolved_package_info_is_completed() {
        ArchConfiguration.get().setProperty(MAX_ITERATIONS_FOR_PACKAGE_INFO, "0");

        JavaPackage annotatedPackage = new ClassFileImporter().importClass(WithinAnnotatedPackage.class).getPackage();
        Optional<? extends HasAnnotations<?>> packageInfo = annotatedPackage.tryGetPackageInfo();
        assertThat(packageInfo).isPresent();
        HasAnnotations<?> info = packageInfo.get();
        assertThat(info).isInstanceOf(JavaClass.class);
        assertThat(((JavaClass) info).isFullyImported())
                .as("a resolved package-info must be fully imported (i.e. completed)")
                .isTrue();
        assertThat(annotatedPackage.getAnnotations())
                .as("annotations of a resolved package-info must be available")
                .isNotEmpty();
        assertThat(annotatedPackage.isAnnotatedWith(PackageLevelAnnotation.class)).isTrue();
    }

    /**
     * Edge case: Importing a class at the classpath root without a package, i.e. with the "default package".
     * Not the highest priority, but it would be good to have some consistent handling here. I (schulzjo-tng) will also look
     * into setting up some test coverage for this.
     */
    @Test
    void finding3_default_package_has_no_bogus_dot_package_info() throws Exception {
        // A class in a named package cannot reference the default package directly, hence Class.forName.
        JavaClass defaultPackageClass = new ClassFileImporter().importClass(Class.forName("DefaultPackageFixture"));

        assertThat(defaultPackageClass.getPackage().getClasses())
                .extracting(JavaClass::getName)
                .as("classes of the default package")
                .containsExactly("DefaultPackageFixture");
    }

    /**
     * Finding: ImportOption.DO_NOT_INCLUDE_PACKAGE_INFOS must also be honored by automatic resolution.
     */
    @Test
    void finding4_do_not_include_package_infos_is_honored() {
        JavaClasses classes = new ClassFileImporter()
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_PACKAGE_INFOS)
                .importPackagesOf(WithinAnnotatedPackage.class);

        assertThat(classes.get(WithinAnnotatedPackage.class).getPackage().tryGetPackageInfo())
                .as("package-info must stay excluded when DO_NOT_INCLUDE_PACKAGE_INFOS is set")
                .isEmpty();
    }

    /**
     * Finding: DependencyResolutionProcessTestUtils.disableAllIterationsExcept(...) must also
     * disable the (new) package-info resolution, like it does for all other dependency sorts.
     */
    @Test
    void finding5_disable_all_iterations_also_disables_package_info() {
        JavaClass otherClass = DependencyResolutionProcessTestUtils.ImporterWithAdjustedResolutionRuns
                .disableAllIterationsExcept(MAX_ITERATIONS_FOR_MEMBER_TYPES_PROPERTY_NAME)
                .importClass(OtherClass.class);

        assertThat(otherClass.getPackage().tryGetPackageInfo())
                .as("package-info must not be resolved when all other iterations are disabled")
                .isEmpty();
    }
}
