// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics

import com.osucad.framework.graphics.rendering.pipes.SpritePipe
import com.osucad.framework.graphics.rendering.textures.Texture

@DrawableDsl
class Sprite : Drawable() {
    override val renderPipe get() = SpritePipe

    var texture: Texture? = null
        set(value) {
            field = value
            if (value != null && size == Zero)
                size = value.displaySize
        }

    companion object {
        inline operator fun invoke(block: Sprite.() -> Unit): Sprite = Sprite().apply(block)
    }
}
