// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics.rendering

import com.osucad.framework.graphics.Container
import com.osucad.framework.graphics.Drawable
import com.osucad.framework.graphics.rendering.pipes.InstructionSet
import com.osucad.framework.utils.Disposable

class RenderGroup internal constructor(
    val root: Container,
) : Disposable {
    val instructionSet = InstructionSet()

    val transform get() = root.globalTransform
    val color get() = root.globalColor

    var structureDidChange = true
        internal set

    val updated = mutableListOf<Drawable>()

    fun onChildUpdate(child: Drawable) {
        if (structureDidChange || child.updated)
            return

        child.updated = true
        updated += child
    }

    fun onStructureChanged() {
        structureDidChange = true
    }

    override var isDisposed = false
        private set

    override fun dispose() {
        if (isDisposed)
            return

        isDisposed = true
        instructionSet.dispose()
    }
}
