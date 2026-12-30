// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics.rendering.shaders

import com.osucad.framework.graphics.rendering.textures.TextureSource
import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KProperty

abstract class Shader(
    val glProgram: GlProgram,
) {
    val groups: List<UniformGroup>
        field = mutableListOf<UniformGroup>()

    val textures: List<TextureBinding>
        field = mutableListOf<TextureBinding>()

    protected fun <T : UniformGroup> group(group: T): T = group.also { groups += it }

    protected fun texture(name: String): TextureBinding {
        return TextureBinding(name).also { textures += it }
    }
}

class TextureBinding(
    val name: String,
) : ReadWriteProperty<Shader, TextureSource?> {
    internal var value: TextureSource? = null

    override fun getValue(
        thisRef: Shader, property: KProperty<*>
    ): TextureSource? {
        return value
    }

    override fun setValue(
        thisRef: Shader, property: KProperty<*>, value: TextureSource?
    ) {
        if (value == this.value) return

        this.value = value
    }
}
