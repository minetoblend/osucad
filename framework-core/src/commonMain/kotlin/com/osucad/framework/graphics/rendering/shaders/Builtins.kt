package com.osucad.framework.graphics.rendering.shaders

class GlobalUniforms : UniformGroup("GlobalUniforms") {
    var projection by mat3("uProjection")
}