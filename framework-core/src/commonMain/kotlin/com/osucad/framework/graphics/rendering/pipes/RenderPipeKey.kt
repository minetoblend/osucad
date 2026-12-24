// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

@file:OptIn(ExperimentalAtomicApi::class)

package com.osucad.framework.graphics.rendering.pipes

import com.osucad.framework.graphics.rendering.Renderer
import kotlin.concurrent.atomics.AtomicInt
import kotlin.concurrent.atomics.ExperimentalAtomicApi
import kotlin.concurrent.atomics.fetchAndIncrement


abstract class RenderPipeKey<out T : RenderPipe<*>>(
    val createInstance: (Renderer) -> T,
) {
    val id: Int = uid.fetchAndIncrement()

    companion object {
        private val uid = AtomicInt(0)
    }
}
