// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics.rendering.textures

import com.osucad.framework.events.Event
import com.osucad.framework.events.EventSource
import com.osucad.framework.graphics.rendering.NativeBuffer
import com.osucad.framework.math.Vector2
import com.osucad.framework.math.Vector2I
import com.osucad.framework.utils.Disposable
import com.osucad.framework.utils.throwIfDisposed

sealed class TextureSource(
    var style: TextureStyle,
) : Disposable {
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

    fun invalidate() {
        version++
    }

    override fun dispose() {
        if (isDisposed)
            return

        isDisposed = true
        onDispose(this)
        onDispose.removeAllListeners()
    }

    class Bitmap(
        bitmap: PlatformBitmap,
        isPremultiplied: Boolean = true,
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

        var isPremultiplied = isPremultiplied
            set(value) {
                if (field == value)
                    return

                field = value
                invalidate()
            }

        override val size: Vector2I get() = bitmap.size


        override fun dispose() {
            if (isDisposed)
                return

            super.dispose()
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

        override val size = Vector2I(width, height)
    }
}

