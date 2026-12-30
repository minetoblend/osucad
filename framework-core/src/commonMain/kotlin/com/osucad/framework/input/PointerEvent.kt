// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.input

import com.osucad.framework.graphics.Drawable
import com.osucad.framework.math.Vector2

enum class PointerEventType {
    Up,
    Down,
    Move,
    Click,
    Hover,
    HoverLost,
    Leave,
}

enum class PointerType {
    Mouse,
    Touch,
    Pen,
    Unknown,
}

enum class PointerButton {
    Left,
    Middle,
    Right,
    Back,
    Forward,
}

data class PointerEvent(
    val type: PointerEventType,
    val screenSpacePosition: Vector2,
    val lastScreenSpacePosition: Vector2 = screenSpacePosition,
    val pointerId: Int,
    val button: PointerButton? = null,
    val pointerType: PointerType = Unknown,
    var press: PointerPress? = null
) : InputEvent() {

    init {
        if (requiresButton) check(button != null)
    }

    internal var target: Drawable? = null

    override fun consume() {
        if (type == Up || type == HoverLost) return

        super.consume()
    }

    override val shouldStopPropagation: Boolean
        get() = type != Up && super.shouldStopPropagation

    /** In the space of the target's parent, the same space as [Drawable.position] */
    val position: Vector2
        get() = target?.parent?.toLocalSpace(screenSpacePosition) ?: screenSpacePosition


    /** In the target's own space, (0, 0) is its top left corner */
    val localPosition: Vector2
        get() = target?.toLocalSpace(screenSpacePosition) ?: screenSpacePosition

    val screenSpaceDelta: Vector2
        get() = screenSpacePosition - lastScreenSpacePosition

    fun preventClick() {
        press?.clickPrevented = true
    }

    /** Pointer movement in parent space */
    val delta: Vector2
        get() = position - (target?.parent?.toLocalSpace(lastScreenSpacePosition) ?: lastScreenSpacePosition)

    private val requiresButton get() = when(type) {
        Down, Up, Click -> true
        else -> false
    }
}
