// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics.rendering.textures

import com.osucad.framework.math.Vector2I
import com.osucad.framework.utils.Disposable

expect class PlatformBitmap : Disposable {
    val size: Vector2I

    override var isDisposed: Boolean
        private set

    override fun dispose()
}

val PlatformBitmap.width: Int get() = size.x
val PlatformBitmap.height: Int get() = size.y
