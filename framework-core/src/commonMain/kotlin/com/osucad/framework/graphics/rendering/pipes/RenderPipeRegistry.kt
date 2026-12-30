// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics.rendering.pipes

import com.osucad.framework.graphics.rendering.Renderer
import com.osucad.framework.utils.Disposable
import com.osucad.framework.utils.DisposableScope
import com.osucad.framework.utils.disposableScope

class RenderPipeRegistry(
    private val renderPipes: List<RenderPipe?>
) : DisposableScope by disposableScope() {
    operator fun <T : RenderPipe> get(key: RenderPipeKey<T>): T {
        @Suppress("UNCHECKED_CAST")
        return renderPipes.getOrNull(key.id) as? T ?: error("No pipe registered for $key")
    }

    init {
        onDispose += {
            for (pipe in renderPipes.filterIsInstance<Disposable>())
                pipe.dispose()
        }
    }

    companion object {
        operator fun invoke(block: Builder.() -> Unit): RenderPipeRegistry = Builder().apply(block).build()
    }

    class Builder {
        private val renderPipes = mutableListOf<RenderPipe?>()

        context(renderer: Renderer)
        operator fun RenderPipeKey<*>.unaryPlus() {
            while (renderPipes.size <= id)
                renderPipes += null

            renderPipes[id] = createInstance(renderer)
        }

        internal fun build(): RenderPipeRegistry = RenderPipeRegistry(renderPipes)
    }
}
