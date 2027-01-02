// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.platform

import com.osucad.framework.events.EventSource
import com.osucad.framework.math.Vector2I
import com.osucad.framework.utils.Disposable

interface Surface : Disposable {
    val size: Vector2I
    val pixelRatio: Float

    val onResize: EventSource<Surface>

    val width: Int get() = size.x
    val height: Int get() = size.y
}
