// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics.rendering.shaders

class GlobalUniforms : UniformGroup("GlobalUniforms") {
    var projection by mat3("uProjection")
}