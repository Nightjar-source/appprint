// Shared UI-free core + Compose Multiplatform UI shared by Android (shipping),
// Desktop JVM (verification target) and iOS (targets declared; wire on macOS).
// Follows the Compose Multiplatform 1.13 conventions (AGP 9 built-in Kotlin).
import org.gradle.api.tasks.testing.Test

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kotlin.multiplatform.library)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

// Keep Material 3 on the expressive line everywhere; the Compose plugin would
// otherwise pull the stable material3 back in and expressive theming APIs break.
// AndroidX M3 1.5.0 has no iOS target, so it cannot replace the KMP artifact here.
configurations.all {
    resolutionStrategy {
        force(libs.material3.expressive.get().toString())
    }
}

// Deterministic generated-Res package — never depends on gradle's default naming.
compose.resources {
    packageOfResClass = "com.appprint.studio.generated.resources"
}

kotlin {
    android {
        namespace = "com.appprint.studio.shared"
        compileSdk {
            version = release(37) {
                minorApiLevel = 1
            }
        }
        minSdk = 26
        // Enables Compose Multiplatform resources (Res class + accessors) for the androidLibrary target
        androidResources {
            enable = true
        }
        withHostTest {
            isIncludeAndroidResources = true
        }
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        }
    }

    jvm()

    @OptIn(org.jetbrains.kotlin.gradle.ExperimentalWasmDsl::class)
    wasmJs {
        browser()
        binaries.executable()
    }

    // iosX64 غير مدعوم من Compose/Navigation3 في هذه التركيبة — arm64 فقط حتى تُدعم
    listOf(
        iosArm64(),
        iosSimulatorArm64(),
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "AppPrint"
            isStatic = true
        }
    }

    sourceSets {
        commonMain.dependencies {
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.ui)
            // Bundled fonts (Cairo · Reem Kufi) via official Compose resources for library modules
            implementation(compose.components.resources)
            // Material 3 Expressive theming (official Compose Multiplatform guidance:
            // "Decoupled Material3 versioning" — the expressive APIs live in the alpha
            // Material3 artifact and need to be requested explicitly).
            implementation(libs.material3.expressive)
            implementation(compose.materialIconsExtended)
            implementation(libs.material3.adaptive)
            // Real backdrop blur for the M3 Expressive liquid-glass chrome (all targets).
            implementation(libs.haze)
            implementation(libs.haze.blur)
            implementation(libs.haze.blur.materials)
            implementation(libs.ui.tooling.preview)

            implementation(libs.lifecycle.viewmodel)
            implementation(libs.lifecycle.viewmodel.compose)
            implementation(libs.lifecycle.runtime.compose)
            implementation(libs.lifecycle.viewmodel.navigation3)
            implementation(libs.navigation3.runtime)
            implementation(libs.navigation3.ui.multiplatform)

            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.serialization.core)
            implementation(libs.kotlinx.serialization.json)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.junit4)
        }
        androidMain.dependencies {
            // image picker + camera capture launchers live behind expect composables
            implementation(libs.androidx.activity)
            implementation(libs.androidx.activity.compose)
            implementation(libs.androidx.core.ktx)
            implementation(libs.androidx.exifinterface)
            implementation(libs.androidx.datastore.preferences)
            implementation(libs.ui.tooling)
        }
        jvmMain.dependencies {
            // Skia-backed Compose for Desktop comes transitively via the Compose plugin
        }
        wasmJsMain.dependencies {
            // Web target: IndexedDB-free localStorage persistence + canvas export are in wasmJsMain.
        }
        named("androidHostTest") {
            dependencies {
                implementation(libs.robolectric)
                implementation(libs.androidx.test.core.ktx)
                implementation(libs.ui.test.junit4)
                implementation(libs.ui.test.manifest)
            }
        }
        iosMain.dependencies {
            // iOS actuals are placeholders — enable the iosApp on macOS
        }
    }
}

// Full diagnostics for unit tests — assertion messages and stack traces are always printed.
tasks.withType<Test>().configureEach {
    testLogging {
        events("failed", "passed")
        showStandardStreams = true
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
    }
}


