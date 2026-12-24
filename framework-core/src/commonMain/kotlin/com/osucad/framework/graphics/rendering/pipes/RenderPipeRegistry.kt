// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics.rendering.pipes

import com.osucad.framework.graphics.rendering.Renderer

class RenderPipeRegistry(
    private val renderPipes: List<RenderPipe<*>?>
) {


    operator fun <T : RenderPipe<*>> get(key: RenderPipeKey<T>): T {
        @Suppress("UNCHECKED_CAST")
        return renderPipes.getOrNull(key.id) as? T ?: error("No pipe registered for $key")
    }

    companion object {
        operator fun invoke(block: Builder.() -> Unit): RenderPipeRegistry = Builder().apply(block).build()
    }

    class Builder {
        private val renderPipes = mutableListOf<RenderPipe<*>?>()

        context(renderer: Renderer)
        operator fun RenderPipeKey<*>.unaryPlus() {
            while (renderPipes.size <= id)
                renderPipes += null

            renderPipes[id] = createInstance(renderer)
        }

        internal fun build(): RenderPipeRegistry = RenderPipeRegistry(renderPipes)
    }
}