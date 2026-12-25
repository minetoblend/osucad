// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics.rendering.shaders

// TODO: add a LocalUniforms group (mat3 uTransform), set once per render group
class GlobalUniforms : UniformGroup("GlobalUniforms") {
    var projection by mat3("uProjection")
}

class LocalUniforms : UniformGroup("LocalUniforms") {
    var transform by mat3("uTransform")
}