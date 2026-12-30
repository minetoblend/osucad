// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics

import com.osucad.framework.di.MutableDependencyContainer
import com.osucad.framework.input.InputManager
import com.osucad.framework.timing.FramedClock
import com.osucad.framework.timing.ManualClock
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class DrawableHierarchyTest {
    private class LifecycleDrawable : Drawable() {
        val calls = mutableListOf<String>()
        var parentInLoadComplete: Container? = null

        override fun loadComplete() {
            super.loadComplete()
            calls += "loadComplete"
            parentInLoadComplete = parent
        }

        override fun update() {
            super.update()
            calls += "update"
        }
    }

    @Test
    fun loadCompleteRunsOnceBeforeTheFirstUpdate() {
        val child = LifecycleDrawable()
        val root = Container()
        root.add(child)
        root.load(FramedClock(ManualClock()), MutableDependencyContainer())
        assertEquals(LoadState.Ready, child.loadState)
        assertEquals(emptyList(), child.calls.toList())

        root.updateSubTree()
        root.updateSubTree()

        assertEquals(LoadState.Loaded, child.loadState)
        assertEquals(listOf("loadComplete", "update", "update"), child.calls.toList())
        assertSame(root, child.parentInLoadComplete)
    }

    @Test
    fun loadCompleteWaitsUntilVisible() {
        val child = LifecycleDrawable()
        child.visible = false
        child.load(FramedClock(ManualClock()), MutableDependencyContainer())

        child.updateSubTree()
        assertEquals(emptyList(), child.calls.toList())

        child.visible = true
        child.updateSubTree()
        assertEquals(listOf("loadComplete", "update"), child.calls.toList())
    }

    @Test
    fun findsTheClosestMatchingParent() {
        val child = Container()
        val inner = InputManager()
        val outer = InputManager()
        val middle = Container()
        middle.add(child)
        inner.add(middle)
        outer.add(inner)

        assertSame(middle, child.findClosestParent<Container>())
        assertSame(inner, child.getContainingInputManager())
        assertSame(outer, inner.getContainingInputManager())
        assertNull(outer.getContainingInputManager())
    }

    @Test
    fun isRootedAtChecksAllParents() {
        val child = Container()
        val middle = Container()
        val root = Container()
        middle.add(child)
        root.add(middle)

        assertTrue(child.isRootedAt(middle))
        assertTrue(child.isRootedAt(root))
        assertFalse(child.isRootedAt(child))
        assertFalse(root.isRootedAt(child))

        root.remove(middle, disposeImmediately = false)
        assertTrue(child.isRootedAt(middle))
        assertFalse(child.isRootedAt(root))
    }
}
