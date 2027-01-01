// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics.rendering.batching

import com.osucad.framework.graphics.rendering.Renderer
import com.osucad.framework.graphics.rendering.pipes.InstructionPipe
import com.osucad.framework.graphics.rendering.pipes.InstructionSet
import com.osucad.framework.graphics.rendering.pipes.RenderPipeKey
import com.osucad.framework.math.Color4
import com.osucad.framework.math.Matrix
import com.osucad.framework.utils.DisposableScope
import com.osucad.framework.utils.disposableScope

class BatchPipe(private val renderer: Renderer) : InstructionPipe<Batch>, DisposableScope by disposableScope() {
    companion object : RenderPipeKey<BatchPipe>(::BatchPipe)

    private val batchers = HashMap<InstructionSet, Batcher>()

    init {
        onDispose += {
            for (batcher in batchers.values)
                batcher.dispose()
        }
    }

    fun begin(instructionSet: InstructionSet) {
        getBatcher(instructionSet).begin()
    }

    fun addToBatch(batchable: BatchableSprite, instructionSet: InstructionSet) {
        getBatcher(instructionSet).add(batchable)
    }

    fun breakBatch(instructionSet: InstructionSet) {
        getBatcher(instructionSet).breakBatch(instructionSet)
    }

    fun setLocalUniforms(instructionSet: InstructionSet, transform: Matrix, color: Color4) {
        getBatcher(instructionSet).setLocalUniforms(transform, color)
    }

    fun pushMask(maskingInfo: MaskingInfo, instructionSet: InstructionSet): UInt {
        return getBatcher(instructionSet).pushMask(maskingInfo)
    }

    fun updateMask(index: UInt, maskingInfo: MaskingInfo, instructionSet: InstructionSet) {
        getBatcher(instructionSet).updateMask(index, maskingInfo)
    }

    fun popMask(instructionSet: InstructionSet) {
        getBatcher(instructionSet).popMask()
    }

    override fun execute(instruction: Batch) {
        if (instruction.objects.isEmpty())
            return

        instruction.batcher.executeBatch(instruction)
    }

    private fun getBatcher(instructionSet: InstructionSet) = batchers.getOrPut(instructionSet) {
        val batcher = Batcher(
            renderer = renderer,
            numTextures = 16,
            globalUniforms = renderer.uniforms,
            maxQuads = 1024,
        )
        instructionSet.onDispose += {
            batchers.remove(instructionSet)?.dispose()
        }
        batcher
    }
}
