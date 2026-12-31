// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl

plugins {
    alias(libs.plugins.kotlin.multiplatform)
}

group = "com.osucad"
version = "0.1-SNAPSHOT"

val skikoWasmRuntime = configurations.create("skikoWasmRuntime") {
    isCanBeConsumed = false
}

dependencies {
    skikoWasmRuntime(libs.skiko.wasm.runtime)
}

// same as in framework-core, resources of a dependency don't end up in the bundle
val unpackSkikoWasmRuntime = tasks.register<Sync>("unpackSkikoWasmRuntime") {
    from({ skikoWasmRuntime.map { zipTree(it) } }) {
        exclude("META-INF/**")
    }
    into(layout.buildDirectory.dir("skiko-wasm-runtime"))
}

kotlin {
    compilerOptions {
        freeCompilerArgs.addAll(
            "-Xexpect-actual-classes",
            "-Xcontext-sensitive-resolution",
            "-Xcollection-literals",
        )
        optIn.add("kotlin.text.unicode.ExperimentalUnicodeApi")
    }

    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        browser()
        binaries.executable()
    }

    sourceSets {
        wasmJsMain {
            resources.srcDir(unpackSkikoWasmRuntime)
            dependencies {
                implementation(projects.frameworkCore)
            }
        }
    }
}
