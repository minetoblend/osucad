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

val skikoWasmRuntime = configurations.create("skikoWasmRuntime") {
    isCanBeConsumed = false
}

dependencies {
    skikoWasmRuntime(libs.skiko.wasm.runtime)
}

// skiko's klib imports ./skiko.mjs, which has to be next to the compiled output for webpack to find it
val unpackSkikoWasmRuntime = tasks.register<Sync>("unpackSkikoWasmRuntime") {
    from({ skikoWasmRuntime.map { zipTree(it) } }) {
        exclude("META-INF/**")
    }
    into(layout.buildDirectory.dir("skiko-wasm-runtime"))
}

kotlin {
    jvmToolchain(25)

    compilerOptions {
        freeCompilerArgs.addAll(
            "-Xexpect-actual-classes",
            "-Xcontext-sensitive-resolution",
            "-Xcollection-literals",
        )
        optIn.add("kotlin.text.unicode.ExperimentalUnicodeApi")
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
            implementation(libs.skiko)
        }

        wasmJsMain {
            resources.srcDir(unpackSkikoWasmRuntime)
            dependencies {
                api(libs.kotlin.wrappers.browser)
            }
        }

        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}
