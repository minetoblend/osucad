// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics.rendering.batching

import com.osucad.framework.graphics.rendering.Renderer
import com.osucad.framework.graphics.rendering.pipes.InstructionPipe
import com.osucad.framework.graphics.rendering.pipes.InstructionSet
import com.osucad.framework.graphics.rendering.pipes.RenderPipeKey

class BatchPipe(private val renderer: Renderer) : InstructionPipe<Batch> {
    companion object : RenderPipeKey<BatchPipe>(::BatchPipe)

    private val batcher = Batcher(renderer, numTextures = 16, globalUniforms = renderer.uniforms, maxQuads = 1024)

    init {
        renderer.renderStart += {
            batcher.begin()
        }
    }

    fun addToBatch(batchable: BatchableSprite) {
        batcher.add(batchable)
    }

    fun breakBatch(instructionSet: InstructionSet) {
        batcher.breakBatch(instructionSet)
    }

    override fun execute(instruction: Batch) {
        if (instruction.objects.isEmpty())
            return

        batcher.executeBatch(instruction)
    }
}