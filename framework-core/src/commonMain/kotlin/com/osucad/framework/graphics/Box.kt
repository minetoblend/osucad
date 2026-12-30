// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics

import com.osucad.framework.graphics.rendering.textures.Texture

class Box : Sprite() {
    override var texture: Texture
        get() = WHITE
        set(_) {
            error("Cannot change the texture of a Box")
        }

    companion object {
        inline operator fun invoke(block: (@DrawableDsl Box).() -> Unit): Box = Box().apply(block)
    }
}
