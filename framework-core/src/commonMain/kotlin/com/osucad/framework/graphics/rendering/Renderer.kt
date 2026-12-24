// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics.rendering

import com.osucad.framework.events.Event
import com.osucad.framework.events.EventSource
import com.osucad.framework.graphics.Drawable
import com.osucad.framework.graphics.rendering.batching.BatchPipe
import com.osucad.framework.graphics.rendering.batching.Batcher
import com.osucad.framework.graphics.rendering.pipes.DrawablePipe
import com.osucad.framework.graphics.rendering.pipes.Instruction
import com.osucad.framework.graphics.rendering.pipes.InstructionPipe
import com.osucad.framework.graphics.rendering.pipes.InstructionSet
import com.osucad.framework.graphics.rendering.pipes.RenderPipeRegistry
import com.osucad.framework.graphics.rendering.pipes.SpritePipe
import com.osucad.framework.graphics.rendering.shaders.GlobalUniforms
import com.osucad.framework.graphics.rendering.shaders.Shader

abstract class Renderer {
    abstract fun draw(geometry: Geometry, shader: Shader, topology: Topology, start: Int, count: Int)

    val renderStart: EventSource<Unit>
        field = Event()

    val renderEnd: EventSource<Unit>
        field = Event()

    fun beginFrame() {
        instructionSet.reset()
        beginFrameImplementation()
        renderStart(Unit)
    }

    protected abstract fun beginFrameImplementation()

    fun endFrame() {
        pipes[BatchPipe].breakBatch(instructionSet)
        instructionSet.forEach {
            @Suppress("UNCHECKED_CAST")
            val pipe = pipes[it.pipe] as InstructionPipe<Instruction>
            pipe.execute(it)
        }
        renderEnd(Unit)
        endFrameImplementation()
    }

    protected abstract fun endFrameImplementation()

    val uniforms = GlobalUniforms()


    val pipes = RenderPipeRegistry {
        +BatchPipe
        +SpritePipe
    }

    private val instructionSet = InstructionSet()
    fun render(drawable: Drawable) {
        val key = drawable.renderPipe ?: return

        @Suppress("UNCHECKED_CAST")
        val pipe = pipes[key] as DrawablePipe<Drawable>

        pipe.draw(drawable, instructionSet)
    }
}
