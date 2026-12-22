package com.osucad.framework.graphics.rendering

import com.osucad.framework.graphics.rendering.shaders.GlobalUniforms
import com.osucad.framework.graphics.rendering.shaders.Shader

interface Renderer {
    fun draw(geometry: Geometry, shader: Shader, topology: Topology, start: Int, count: Int)
    val uniforms: GlobalUniforms
}
