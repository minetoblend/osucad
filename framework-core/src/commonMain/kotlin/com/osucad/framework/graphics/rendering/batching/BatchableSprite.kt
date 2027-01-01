// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics.rendering.batching

import com.osucad.framework.graphics.BlendMode
import com.osucad.framework.graphics.Sprite
import com.osucad.framework.graphics.rendering.textures.Texture
import com.osucad.framework.math.Color4
import com.osucad.framework.math.Quad

data class BatchableSprite(
    var quad: Quad,
    var texture: Texture,
    var color: Color4,
    var blendMode: BlendMode,
    var isSdf: Boolean = false,
    var isBorder: Boolean = false
) {
    internal var offset = 0
    internal lateinit var batcher: Batcher
    internal lateinit var batch: Batch
    internal var textureId: UInt = 0u
    internal var maskIndex: UInt = 0u

    fun sync(drawable: Sprite) {
        quad = drawable.groupSpaceDrawQuad
        texture = drawable.texture
        color = drawable.groupColorAlpha
        blendMode = drawable.globalBlendMode
    }
}
