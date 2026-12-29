// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics

import com.osucad.framework.graphics.rendering.pipes.SpritePipe
import com.osucad.framework.graphics.rendering.textures.Texture

open class Sprite : Drawable() {
    override val renderPipe get() = SpritePipe

    open var texture: Texture = EMPTY
        set(value) {
            if (field == value)
                return

            field = value
            if (size == Zero)
                size = value.displaySize

            invalidate(RenderPipe)
        }

    companion object {
        inline operator fun invoke(block: (@DrawableDsl Sprite).() -> Unit): Sprite = Sprite().apply(block)
    }
}
