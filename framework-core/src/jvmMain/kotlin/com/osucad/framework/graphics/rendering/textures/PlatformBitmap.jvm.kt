// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics.rendering.textures

import com.osucad.framework.math.Vector2I
import com.osucad.framework.utils.Disposable

actual class PlatformBitmap : Disposable {
    actual val size: Vector2I
        get() = TODO("Not yet implemented")

    actual override var isDisposed: Boolean
        get() = TODO("Not yet implemented")
        set(value) {}

    actual override fun dispose() {
    }
}
