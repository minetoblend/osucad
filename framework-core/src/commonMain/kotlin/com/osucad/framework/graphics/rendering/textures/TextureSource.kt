// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics.rendering.textures

import com.osucad.framework.events.Event
import com.osucad.framework.events.EventSource
import com.osucad.framework.graphics.rendering.NativeBuffer
import com.osucad.framework.math.RectangleI
import com.osucad.framework.math.Vector2I
import com.osucad.framework.utils.Disposable
import com.osucad.framework.utils.throwIfDisposed

sealed class TextureSource(
    var style: TextureStyle,
) : Disposable {
    internal var isDisposable = true

    companion object;

    abstract val size: Vector2I

    val width: Int get() = size.x
    val height: Int get() = size.y

    val onDispose: EventSource<TextureSource>
        field = Event()

    final override var isDisposed = false
        private set

    var version: Int = 0
        private set

    open fun invalidate() {
        version++
    }

    final override fun dispose() {
        if (isDisposed || !isDisposable)
            return

        isDisposed = true
        doDispose()
        onDispose(this)
        onDispose.removeAllListeners()
    }

    protected open fun doDispose() {}

    class Bitmap(
        bitmap: PlatformBitmap,
        style: TextureStyle = TextureStyle.Default,
    ) : TextureSource(style) {
        init {
            bitmap.throwIfDisposed()
        }

        var bitmap = bitmap
            set(value) {
                throwIfDisposed()
                value.throwIfDisposed()

                if (field == value)
                    return

                field.dispose()
                field = value
                invalidate()
            }

        override val size: Vector2I get() = bitmap.size

        override fun doDispose() {
            bitmap.dispose()
        }
    }

    class Buffer(
        width: Int,
        height: Int,
        val data: NativeBuffer,
        style: TextureStyle = TextureStyle.Default,
    ) : TextureSource(style) {
        init {
            require(data.byteSize == width * height * 4)
        }

        var invalidatedRect: RectangleI? = null
            internal set

        var invalidatedSince = 0
            private set

        override val size = Vector2I(width, height)

        fun invalidate(rect: RectangleI) {
            if (invalidatedRect == null)
                invalidatedSince = version
            super.invalidate()
            invalidatedRect = invalidatedRect?.growToFit(rect) ?: rect
        }

        override fun invalidate() = invalidate(RectangleI(0, 0, width, height))
    }

    class RenderTarget(width: Int, height: Int, style: TextureStyle = TextureStyle.Default) : TextureSource(style) {
        override var size = Vector2I(width, height)
            private set

        fun resize(width: Int, height: Int) {
            if (size.x == width && size.y == height)
                return

            size = Vector2I(width, height)
            invalidate()
        }
    }
}
