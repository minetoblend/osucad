// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics.rendering

import com.osucad.framework.graphics.Drawable
import com.osucad.framework.graphics.rendering.batching.Batcher
import com.osucad.framework.graphics.rendering.pipes.RenderPipe
import com.osucad.framework.graphics.rendering.pipes.RenderPipeRegistry
import com.osucad.framework.graphics.rendering.pipes.SpritePipe
import com.osucad.framework.graphics.rendering.shaders.GlobalUniforms
import com.osucad.framework.graphics.rendering.shaders.Shader

abstract class Renderer {
    abstract fun draw(geometry: Geometry, shader: Shader, topology: Topology, start: Int, count: Int)

    val uniforms = GlobalUniforms()

    val batcher = Batcher(this, numTextures = 16, globalUniforms = uniforms, maxQuads = 1024)

    val pipes = RenderPipeRegistry {
        +SpritePipe
    }

    fun draw(drawable: Drawable) {
        val key = drawable.renderPipe ?: return

        @Suppress("UNCHECKED_CAST")
        val pipe = pipes[key] as RenderPipe<Drawable>

        pipe.draw(drawable)
    }
}
