// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics

import com.osucad.framework.graphics.layout.Constraints
import com.osucad.framework.graphics.rendering.textures.Texture
import com.osucad.framework.math.Vector2

class Box : Sprite() {
    override var texture: Texture
        get() = WHITE
        set(_) {
            error("Cannot change the texture of a Box")
        }

    override fun measureContent(constraints: Constraints): Vector2 = Zero

    companion object {
        inline operator fun invoke(block: (@DrawableDsl Box).() -> Unit): Box = Box().apply(block)
    }
}
