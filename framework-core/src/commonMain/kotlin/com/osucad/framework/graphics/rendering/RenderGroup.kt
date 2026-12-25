// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics.rendering

import com.osucad.framework.graphics.Drawable
import com.osucad.framework.graphics.rendering.pipes.InstructionSet

class RenderGroup {
    val instructionSet = InstructionSet()

    val children: List<Drawable>
        field = mutableListOf()

    var structureDidChange = false

    fun add(child: Drawable) {
        check(child.renderGroup == null) { "Child is already in a render group" }
        children += child
        child.renderGroup = this
        structureDidChange = true
    }

    fun remove(child: Drawable) {
        if (child.renderGroup != this)
            return

        children -= child
        child.renderGroup = null
        structureDidChange = true
    }

    val updated = mutableListOf<Drawable>()

    fun onChildUpdate(child: Drawable) {
        if (structureDidChange || child.updated)
            return

        child.updated = true
        updated += child
    }
}
