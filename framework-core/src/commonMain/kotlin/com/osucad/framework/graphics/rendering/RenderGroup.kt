// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics.rendering

import com.osucad.framework.graphics.Container
import com.osucad.framework.graphics.Drawable
import com.osucad.framework.graphics.rendering.pipes.InstructionSet
import com.osucad.framework.math.Color4
import com.osucad.framework.math.Matrix

class RenderGroup(
    val root: Container,
) {
    val instructionSet = InstructionSet()

    val transform get() = root.globalTransform
    val color get() = root.globalColor

    var structureDidChange = true

    val updated = mutableListOf<Drawable>()

    init {
        check(!root.isRenderGroup) { "Cannot create more than one RenderGroup per root container" }

        root.renderGroup = this
        root.isRenderGroup = true
    }

    fun onChildUpdate(child: Drawable) {
        if (structureDidChange || child.updated)
            return

        child.updated = true
        updated += child
    }
}
