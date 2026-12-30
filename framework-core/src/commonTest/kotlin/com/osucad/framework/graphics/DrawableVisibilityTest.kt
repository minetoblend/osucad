// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics

import com.osucad.framework.di.MutableDependencyContainer
import com.osucad.framework.timing.FramedClock
import com.osucad.framework.timing.ManualClock
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DrawableVisibilityTest {
    private class CountingDrawable : Drawable() {
        var updates = 0

        override fun update() {
            updates++
        }
    }

    @Test
    fun globallyVisibleIncludesAllParents() {
        val child = Container()
        val middle = Container { children = [child] }
        val top = Container { children = [middle] }
        assertTrue(child.globallyVisible)

        top.visible = false
        assertTrue(child.visible)
        assertFalse(child.globallyVisible)

        top.visible = true
        assertTrue(child.globallyVisible)

        child.visible = false
        assertFalse(child.globallyVisible)
        assertTrue(middle.globallyVisible)
    }

    @Test
    fun hiddenDrawablesAreNotUpdated() {
        val child = CountingDrawable()
        val sibling = CountingDrawable()
        val middle = Container { children = [child] }
        val top = Container { children = [middle, sibling] }
        top.load(FramedClock(ManualClock()), MutableDependencyContainer())

        top.updateSubTree()
        assertEquals(1, child.updates)

        middle.visible = false
        top.updateSubTree()
        assertEquals(1, child.updates)
        assertEquals(2, sibling.updates)

        middle.visible = true
        top.updateSubTree()
        assertEquals(2, child.updates)
    }
}
