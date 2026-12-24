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

    private var activeBatch: Batch? = null

    init {
        renderer.renderStart += {
            activeBatch = null
        }
    }

    fun addToBatch(batchable: BatchableSprite, instructionSet: InstructionSet) {
        val batch = when (val batch = activeBatch) {
            null -> Batch().also {
                activeBatch = it
                instructionSet += it
            }

            else -> batch
        }

        batch.objects += batchable
    }

    fun breakBatch() {
        activeBatch = null
    }

    override fun execute(instruction: Batch) {
        if (instruction.objects.isEmpty())
            return

        val objects = instruction.objects

        batcher.begin()
        for (i in objects.indices)
            batcher.drawQuad(objects[i])
        batcher.end()
    }
}