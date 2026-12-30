// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics.rendering.textures

enum class TextureFilter {
    Linear,
    Nearest,
}

enum class AddressMode {
    ClampToEdge,
    Repeat,
    MirrorRepeat,
}

data class TextureStyle(
    val minFilter: TextureFilter = Linear,
    val magFilter: TextureFilter = Linear,
    val addressModeU: AddressMode = ClampToEdge,
    val addressModeV: AddressMode = ClampToEdge,
) {
    companion object {
        val Default = TextureStyle()
    }
}
