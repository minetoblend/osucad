// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics.rendering

import com.osucad.framework.events.Event
import com.osucad.framework.events.EventSource
import com.osucad.framework.graphics.Container
import com.osucad.framework.graphics.Drawable
import com.osucad.framework.graphics.rendering.batching.BatchPipe
import com.osucad.framework.graphics.rendering.pipes.*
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


    fun render(group: RenderGroup) {
        val batchPipe = pipes[BatchPipe]

        batchPipe.setLocalUniforms(group.instructionSet, group.transform, group.color)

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
            group.root.walkAllChildren { child ->
                pipeOf(child)?.addRenderable(child, group.instructionSet)
            }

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

private inline fun Container.walkAllChildren(block: (Drawable) -> Unit) {
    val stack = ArrayDeque<Drawable>()
    stack.addLast(this)

    while (stack.isNotEmpty()) {
        val current = stack.removeLast()
        block(current)

        if (current !is Container)
            continue

        for (i in current.children.indices.reversed())
            stack.addLast(current.children[i])
    }
}