// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics.rendering.batching

import com.osucad.framework.graphics.rendering.pipes.Instruction
import com.osucad.framework.graphics.rendering.textures.TextureSource

class Batch(val batcher: Batcher) : Instruction {
    override val pipe = BatchPipe

    val objects = mutableListOf<BatchableSprite>()
    val textures = mutableListOf<TextureSource>()
    var start = -1

    val size get() = objects.size
}
