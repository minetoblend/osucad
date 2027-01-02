// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.platform

import com.osucad.framework.events.Event
import com.osucad.framework.events.EventSource
import com.osucad.framework.math.Vector2I
import js.objects.unsafeJso
import web.device.devicePixelRatio
import web.html.HTMLCanvasElement
import web.resize.ResizeObserver
import web.resize.ResizeObserverBoxOptions
import web.resize.ResizeObserverEntry
import web.resize.contentBox
import web.resize.devicePixelContentBox
import kotlin.math.roundToInt

class CanvasSurface(val canvas: HTMLCanvasElement) : Surface {
    override var size: Vector2I = Vector2I(canvas.width, canvas.height)
        private set

    val width: Int get() = size.x
    val height: Int get() = size.y

    override val pixelRatio: Float
        get() = devicePixelRatio.toFloat()

    override val onResize: EventSource<Surface>
        field = Event<Surface>()

    override var isDisposed = false
        private set

    private var pendingSize = size

    private val resizeObserver = ResizeObserver { entries, _ ->
        val entry = entries[0]
        pendingSize = if (supportsDevicePixelContentBoxSize(entry)) {
            entry.devicePixelContentBoxSize[0].let {
                Vector2I(it.inlineSize.roundToInt(), it.blockSize.roundToInt())
            }
        } else {
            entry.contentBoxSize[0].let {
                Vector2I((it.inlineSize * devicePixelRatio).roundToInt(), (devicePixelRatio * it.blockSize).roundToInt())
            }
        }
    }

    init {
        try {
            resizeObserver.observe(canvas, options = unsafeJso {
                box = ResizeObserverBoxOptions.devicePixelContentBox
            })
        } catch (_: Throwable) { // thanks safari
            resizeObserver.observe(canvas, options = unsafeJso {
                box = ResizeObserverBoxOptions.contentBox
            })
        }
    }

    fun beginFrame() {
        if (size != pendingSize) {
            size = pendingSize
            canvas.width = size.x
            canvas.height = size.y

            onResize(this)
        }
    }

    override fun dispose() {
        if (isDisposed)
            return

        isDisposed = true

        resizeObserver.disconnect()
        onResize.removeAllListeners()
    }
}


private fun supportsDevicePixelContentBoxSize(entry: ResizeObserverEntry): Boolean =
    js("'devicePixelContentBoxSize' in entry")
