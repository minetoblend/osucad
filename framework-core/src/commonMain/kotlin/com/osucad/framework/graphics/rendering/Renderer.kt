// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics.rendering

import com.osucad.framework.events.Event
import com.osucad.framework.events.EventSource
import com.osucad.framework.graphics.Drawable
import com.osucad.framework.graphics.rendering.batching.BatchPipe
import com.osucad.framework.graphics.rendering.pipes.DrawablePipe
import com.osucad.framework.graphics.rendering.pipes.Instruction
import com.osucad.framework.graphics.rendering.pipes.InstructionPipe
import com.osucad.framework.graphics.rendering.pipes.InstructionSet
import com.osucad.framework.graphics.rendering.pipes.RenderPipe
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
        beginFrameImplementation()
        renderStart(Unit)
    }

    protected abstract fun beginFrameImplementation()

    fun endFrame() {
        renderEnd(Unit)
        endFrameImplementation()
    }

    protected abstract fun endFrameImplementation()

    val uniforms = GlobalUniforms()


    val pipes = RenderPipeRegistry {
        +BatchPipe
        +SpritePipe
    }


    // TODO: own a LocalUniforms (pass it to the batchers), set transform = group.transform before execute
    fun render(group: RenderGroup) {
        val batchPipe = pipes[BatchPipe]

        batchPipe.setTransform(group.instructionSet, group.transform)

        if (!group.structureDidChange) {
            for (child in group.updated) {
                val pipe = pipeOf(child) ?: continue
                if (pipe.validateRenderable(child)) {
                    group.structureDidChange = true
                    break
                }
            }
        }

        if (group.structureDidChange) {
            group.instructionSet.reset()
            batchPipe.begin(group.instructionSet)
            for (child in group.children)
                pipeOf(child)?.addRenderable(child, group.instructionSet)
            batchPipe.breakBatch(group.instructionSet)
            group.structureDidChange = false
        } else {
            for (child in group.updated) {
                pipeOf(child)?.updateRenderable(child)
            }
        }

        for (child in group.updated) child.updated = false
        group.updated.clear()
        group.instructionSet.forEach {
            @Suppress("UNCHECKED_CAST")
            (pipes[it.pipe] as InstructionPipe<Instruction>).execute(it)
        }
    }

    @Suppress("UNCHECKED_CAST")
    private fun pipeOf(drawable: Drawable): DrawablePipe<Drawable>? =
        pipes[drawable.renderPipe ?: return null] as DrawablePipe<Drawable>
}
