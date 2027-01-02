//gl.clearColor(0f, 0f, 0f, 1f)
//        gl.clear(COLOR_BUFFER_BIT + DEPTH_BUFFER_BIT) SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics.rendering

import com.osucad.framework.events.Event
import com.osucad.framework.events.EventSource
import com.osucad.framework.graphics.Container
import com.osucad.framework.graphics.Drawable
import com.osucad.framework.graphics.effects.BackgroundPipe
import com.osucad.framework.graphics.effects.BorderPipe
import com.osucad.framework.graphics.effects.ClipPipe
import com.osucad.framework.graphics.effects.Effect
import com.osucad.framework.graphics.rendering.batching.BatchPipe
import com.osucad.framework.graphics.rendering.pipes.*
import com.osucad.framework.graphics.rendering.shaders.GlobalUniforms
import com.osucad.framework.graphics.rendering.shaders.Shader
import com.osucad.framework.graphics.rendering.textures.RenderTarget
import com.osucad.framework.math.Color4
import com.osucad.framework.utils.fastForEach
import com.osucad.framework.utils.fastForEachReverse
import com.osucad.framework.utils.throwIfDisposed

abstract class Renderer(additionalPipes: List<RenderPipeKey<*>> = emptyList()) {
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
        +RenderGroupPipe
        +SpriteTextPipe
        +ClipPipe
        +BorderPipe
        +BackgroundPipe
        for (pipe in additionalPipes)
            +pipe
    }


    fun render(group: RenderGroup) {
        if (!group.root.visible)
            return

        group.throwIfDisposed()
        val batchPipe = pipes[BatchPipe]

        batchPipe.setLocalUniforms(group.instructionSet, group.transform, group.color)

        if (!group.structureDidChange) {
            updateEffects(group.root, group.instructionSet)

            for (child in group.updated) {
                if (!child.globallyVisible) continue

                if ((child as? Container)?.ownRenderGroup == null) {
                    updateEffects(child, group.instructionSet)
                }

                val pipe = pipeOf(child) ?: continue
                if (pipe.validateRenderable(child)) {
                    group.onStructureChanged()
                    break
                }
            }
        }

        if (group.structureDidChange) {
            group.instructionSet.reset()
            batchPipe.begin(group.instructionSet)
            collectRenderablesRecursive(group.root, group, batchPipe)
            batchPipe.breakBatch(group.instructionSet)
            group.structureDidChange = false
        } else {
            for (child in group.updated) {
                if (child.globallyVisible)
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

    abstract fun bindRenderTarget(target: RenderTarget?)

    abstract fun clear(color: Color4)

    private fun collectRenderablesRecursive(drawable: Drawable, group: RenderGroup, batchPipe: BatchPipe) {
        if (!drawable.visible)
            return

        val nested = (drawable as? Container)?.ownRenderGroup
        if (nested != null && nested != group) {
            batchPipe.breakBatch(group.instructionSet)
            group.instructionSet += RenderGroupInstruction(nested)
        } else {
            pushEffects(drawable, group.instructionSet)
            pipeOf(drawable)?.addRenderable(drawable, group.instructionSet)
            if (drawable is Container) {
                drawable.children.fastForEach { child ->
                    collectRenderablesRecursive(child, group, batchPipe)
                }
            }

            popEffects(drawable, group.instructionSet)
        }
    }

    private fun pushEffects(drawable: Drawable, instructionSet: InstructionSet) {
        drawable.effects.fastForEach { effect ->
            effectPipeOf(effect).push(effect, drawable, instructionSet)
        }
    }

    private fun popEffects(drawable: Drawable, instructionSet: InstructionSet) {
        drawable.effects.fastForEachReverse { effect ->
            effectPipeOf(effect).pop(effect, drawable, instructionSet)
        }
    }

    private fun updateEffects(drawable: Drawable, instructionSet: InstructionSet) {
        drawable.effects.fastForEach {
            effectPipeOf(it).update(it, drawable, instructionSet)
        }
    }

    @Suppress("UNCHECKED_CAST")
    private fun pipeOf(drawable: Drawable): DrawablePipe<Drawable>? =
        pipes[drawable.renderPipe ?: return null] as DrawablePipe<Drawable>

    @Suppress("UNCHECKED_CAST")
    private fun effectPipeOf(effect: Effect): EffectPipe<Effect> =
        pipes[effect.pipe] as EffectPipe<Effect>
}
