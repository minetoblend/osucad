// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics.rendering.batching

import com.osucad.framework.graphics.rendering.textures.Texture
import com.osucad.framework.math.Color4
import com.osucad.framework.math.Matrix
import com.osucad.framework.math.Quad

class BatchableSprite(
    val quad: Quad,
    val texture: Texture,
    val transform: Matrix,
    val color: Color4,
)
