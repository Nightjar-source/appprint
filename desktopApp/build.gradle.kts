// Windows / Linux / macOS native program — Compose Desktop host for the shared UI.
// Uses the exact same shared/src/jvmMain PlatformActions actuals (file I/O, AWT picker,
// javax.print fallback) — no WebView, no browser wrapper.
plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kotlin.compose)
}

java { toolchain { languageVersion.set(JavaLanguageVersion.of(21)) } }

dependencies {
    implementation(project(":shared"))
    implementation(compose.desktop.currentOs)
    implementation(libs.kotlinx.coroutines.swing)
}

compose.desktop {
    application {
        mainClass = "com.appprint.studio.DesktopAppKt"
        nativeDistributions {
            // Every desktop platform, same version (2.1.143): Windows EXE+MSI, Linux deb+rpm,
            // macOS dmg. Each format is built on its own CI runner (the JDK jpackage tool only
            // builds the host OS's native format); on Windows only Exe/Msi tasks are run.
            targetFormats(
                org.jetbrains.compose.desktop.application.dsl.TargetFormat.Exe,
                org.jetbrains.compose.desktop.application.dsl.TargetFormat.Msi,
                org.jetbrains.compose.desktop.application.dsl.TargetFormat.Deb,
                org.jetbrains.compose.desktop.application.dsl.TargetFormat.Rpm,
                org.jetbrains.compose.desktop.application.dsl.TargetFormat.Dmg,
            )
            packageName = "AppPrint"
            packageVersion = "2.1.143"
            // jpackage/MSI metadata must stay ASCII: non-ASCII values break
            // jpackage's args-file decoding on GitHub-hosted Windows runners.
            description = "AppPrint Studio"
            vendor = "Nightjar"
            copyright = "Copyright 2026 Nightjar"
            windows {
                // One branded .ico for the EXE, MSI, Start-menu entry, desktop shortcut and
                // taskbar. Multi-resolution (16..256 px) so nothing is blurred in the shell.
                iconFile.set(project.file("icons/AppPrint.ico"))
                menuGroup = "AppPrint"
                // Must be a valid 8-4-4-4-12 hexadecimal UUID; jpackage/MSI rejects anything else.
                upgradeUuid = "8F3C2A1E-6D4B-4F0A-9C21-2026AABBCCDD"
            }
            linux {
                // Same branded artwork as PNG for the .deb/.rpm application entry.
                iconFile.set(project.file("icons/AppPrint.png"))
                menuGroup = "AppPrint"
                shortcut = true
            }
            macOS {
                // Same version + bundle id as the Windows/Android editions.
                bundleID = "com.appprint.studio"
                dockName = "AppPrint"
            }
        }
    }
}

