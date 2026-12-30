// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics.rendering.textures

import com.osucad.framework.math.Vector2I
import com.osucad.framework.utils.Disposable
import web.images.ImageBitmap

actual class PlatformBitmap(
    val image: ImageBitmap
) : Disposable {
    actual val size = Vector2I(image.width, image.height)

    actual override var isDisposed = false
        private set

    actual override fun dispose() {
        if (isDisposed)
            return

        isDisposed = true
        image.close()
    }
}
