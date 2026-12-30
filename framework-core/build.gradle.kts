// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import java.util.Properties

plugins {
    alias(libs.plugins.kotlin.multiplatform)
}

group = "com.osucad"
version = "0.1-SNAPSHOT"

val localProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.isFile)
        file.inputStream().use { load(it) }
}

kotlin {
    jvmToolchain(25)

    compilerOptions {
        freeCompilerArgs.addAll(
            "-Xexpect-actual-classes",
            "-Xcontext-sensitive-resolution",
            "-Xcollection-literals",
        )
    }

    jvm()

    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        browser {
            testTask {
                // karma uses chrome by default, set firefox.bin in local.properties to use firefox instead
                localProperties.getProperty("firefox.bin")?.let {
                    environment("FIREFOX_BIN", it)
                    useKarma { useFirefoxHeadless() }
                }
            }
        }
        compilerOptions.optIn.add("kotlin.js.ExperimentalWasmJsInterop")
    }

    sourceSets {
        commonMain.dependencies {
            api(libs.kotlinx.coroutines.core)
            api(libs.kotlinx.collections.immutable)
        }

        wasmJsMain.dependencies {
            api(libs.kotlin.wrappers.browser)
        }

        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}
