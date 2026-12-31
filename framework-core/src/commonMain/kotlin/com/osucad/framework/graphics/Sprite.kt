// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics

import com.osucad.framework.graphics.layout.Constraints
import com.osucad.framework.graphics.rendering.pipes.SpritePipe
import com.osucad.framework.graphics.rendering.textures.Texture
import com.osucad.framework.math.Vector2

open class Sprite : Drawable() {
    override val renderPipe get() = SpritePipe

    open var texture: Texture = EMPTY
        set(value) {
            if (field == value)
                return

            field = value
            invalidate(RenderPipe)
            if (width == Wrap || height == Wrap)
                requestLayout()
        }

    override fun measureContent(constraints: Constraints): Vector2 = constraints.constrain(texture.displaySize)

    companion object {
        inline operator fun invoke(block: (@DrawableDsl Sprite).() -> Unit): Sprite = Sprite().apply(block)
    }
}
