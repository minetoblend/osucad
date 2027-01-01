// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2027 Marvin Schürz

package com.osucad.framework.graphics.effects

import com.osucad.framework.graphics.Drawable
import com.osucad.framework.graphics.rendering.Renderer
import com.osucad.framework.graphics.rendering.batching.BatchPipe
import com.osucad.framework.graphics.rendering.batching.MaskingInfo
import com.osucad.framework.graphics.rendering.batching.createMaskingInfo
import com.osucad.framework.graphics.rendering.pipes.EffectPipe
import com.osucad.framework.graphics.rendering.pipes.InstructionSet
import com.osucad.framework.graphics.rendering.pipes.RenderPipeKey
import com.osucad.framework.graphics.shapes.Outline
import com.osucad.framework.graphics.shapes.Shape
import com.osucad.framework.graphics.shapes.SquareShape

/** Masks a drawable to a given [Shape]. */
class Clip(
    val shape: Shape = SquareShape,
) : Effect {
    override val pipe get() = ClipPipe
}

class ClipPipe(private val renderer: Renderer) : EffectPipe<Clip> {
    companion object Key : RenderPipeKey<ClipPipe>(::ClipPipe)

    private val maskingIndices = HashMap<Drawable, UInt>()

    override fun push(
        effect: Clip,
        drawable: Drawable,
        instructionSet: InstructionSet
    ) {
        val maskingInfo = createMaskingInfo(drawable, effect.shape)

        if (drawable !in maskingIndices)
            drawable.onDispose += ::forgetDrawable

        maskingIndices[drawable] = renderer.pipes[BatchPipe].pushMask(maskingInfo, instructionSet)
    }

    private fun forgetDrawable(drawable: Drawable) {
        maskingIndices.remove(drawable)
    }

    override fun pop(
        effect: Clip,
        drawable: Drawable,
        instructionSet: InstructionSet
    ) {
        renderer.pipes[BatchPipe].popMask(instructionSet)
    }

    override fun update(
        effect: Clip,
        drawable: Drawable,
        instructionSet: InstructionSet
    ) {
        val index = maskingIndices[drawable] ?: return

        val maskingInfo = createMaskingInfo(drawable, effect.shape)

        renderer.pipes[BatchPipe].updateMask(index, maskingInfo, instructionSet)
    }
}
