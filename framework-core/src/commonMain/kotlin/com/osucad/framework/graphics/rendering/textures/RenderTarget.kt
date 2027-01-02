// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2027 Marvin Schürz

package com.osucad.framework.graphics.rendering.textures

import com.osucad.framework.utils.DisposableScope
import com.osucad.framework.utils.disposableScope

class RenderTarget(
    width: Int,
    height: Int,
    style: TextureStyle = Default
) : DisposableScope by disposableScope() {
    val source = TextureSource.RenderTarget(width, height, style)
    val texture = Texture(source)

    val size get() = source.size
    val width get() = source.width
    val height get() = source.height

    fun resize(width: Int, height: Int) {
        source.resize(width, height)
    }

    init {
        onDispose += {
            source.dispose()
        }
    }
}
