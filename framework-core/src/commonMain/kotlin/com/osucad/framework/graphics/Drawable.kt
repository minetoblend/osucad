// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics

import com.osucad.framework.events.Event
import com.osucad.framework.events.EventSource
import com.osucad.framework.graphics.rendering.RenderGroup
import com.osucad.framework.graphics.rendering.pipes.RenderPipeKey
import com.osucad.framework.math.Angle
import com.osucad.framework.math.Color4
import com.osucad.framework.math.Matrix
import com.osucad.framework.math.Quad.Companion.transformQuad
import com.osucad.framework.math.Rectangle
import com.osucad.framework.math.Vector2
import com.osucad.framework.utils.Disposable


abstract class Drawable : Disposable {
    internal var renderGroup: RenderGroup? = null

    open val renderPipe: RenderPipeKey<*>? get() = null

    var position: Vector2 = Vector2.Zero
        set(value) {
            field = value
            renderGroup?.onChildUpdate(this)
        }

    internal var updated = false

    var x
        get() = position.x
        set(value) {
            position = position.copy(x = value)
        }

    var y
        get() = position.y
        set(value) {
            position = position.copy(y = value)
        }

    var size: Vector2 = Vector2.Zero
        set(value) {
            field = value
            renderGroup?.onChildUpdate(this)
        }

    var width
        get() = size.x
        set(value) {
            size = size.copy(x = value)
        }

    var height
        get() = size.y
        set(value) {
            size = size.copy(y = value)
        }

    var rotation: Angle = Zero
        set(value) {
            field = value
            renderGroup?.onChildUpdate(this)
        }

    var color: Color4 = White
        set(value) {
            field = value
            renderGroup?.onChildUpdate(this)
        }

    val globalTransform: Matrix
        get() = Matrix.Identity
            .rotate(rotation)
            .translate(position)

    val screenSpaceDrawQuad get() = globalTransform.transformQuad(Rectangle(0f, 0f, width, height).toQuad())


    val onDispose: EventSource<Drawable>
        field = Event()

    final override var isDisposed: Boolean = false
        private set

    override fun dispose() {
        if (isDisposed)
            return

        isDisposed = true
        renderGroup?.remove(this)
        doDispose()
        onDispose(this)
    }

    protected open fun doDispose() {}
}