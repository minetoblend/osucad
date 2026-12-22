package com.osucad.framework.platform

import com.osucad.framework.events.EventSource
import com.osucad.framework.math.Vector2I
import com.osucad.framework.utils.Disposable

interface Surface : Disposable {
    val size: Vector2I
    val pixelRatio: Float

    val onResize: EventSource<Surface>
}
