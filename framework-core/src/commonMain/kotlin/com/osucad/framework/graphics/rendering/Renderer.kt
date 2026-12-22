// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics.rendering

import com.osucad.framework.graphics.rendering.shaders.GlobalUniforms
import com.osucad.framework.graphics.rendering.shaders.Shader

interface Renderer {
    fun draw(geometry: Geometry, shader: Shader, topology: Topology, start: Int, count: Int)
    val uniforms: GlobalUniforms
}
