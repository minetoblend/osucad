// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics

import com.osucad.framework.math.Color4
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class DrawableColorTest {
    @Test
    fun alphaIsCombinedWithTheColor() {
        val drawable = Container { color = Color4(1f, 0.5f, 0f, 0.5f) }
        assertEquals(Color4(1f, 0.5f, 0f, 0.5f), drawable.globalColorAlpha)

        drawable.alpha = 0.5f

        assertEquals(Color4(1f, 0.5f, 0f, 0.25f), drawable.globalColorAlpha)
        assertEquals(Color4(1f, 0.5f, 0f, 0.5f), drawable.color)
    }

    @Test
    fun alphaReachesAllDescendants() {
        val child = Container { alpha = 0.5f }
        val middle = Container { children = [child] }
        val top = Container { children = [middle] }
        assertEquals(0.5f, child.globalColorAlpha.a)

        top.alpha = 0.5f

        assertEquals(0.25f, child.globalColorAlpha.a)
        assertEquals(0.25f, child.groupColorAlpha.a)
    }

    @Test
    fun alphaOfARenderGroupIsLeftToTheGroup() {
        val child = Container()
        val container = Container {
            alpha = 0.5f
            children = [child]
        }
        val group = container.makeRenderGroup()

        assertEquals(1f, child.groupColorAlpha.a)
        assertEquals(0.5f, child.globalColorAlpha.a)
        assertEquals(0.5f, group.color.a)
    }

    @Test
    fun alphaRange() {
        val drawable = Container()

        drawable.alpha = 0f
        assertEquals(0f, drawable.alpha)

        drawable.alpha = 2f
        assertEquals(1f, drawable.alpha)

        assertFailsWith<IllegalArgumentException> { drawable.alpha = -0.5f }
        assertEquals(1f, drawable.alpha)
    }

    @Test
    fun blendModeIsNormalByDefault() {
        assertEquals(BlendMode.Inherit, Container().blendMode)
        assertEquals(BlendMode.Normal, Container().globalBlendMode)
    }

    @Test
    fun blendModeIsInheritedUnlessSet() {
        val inheriting = Container()
        val normal = Container { blendMode = BlendMode.Normal }
        val middle = Container { children = [inheriting, normal] }
        val top = Container { children = [middle] }
        assertEquals(BlendMode.Normal, inheriting.globalBlendMode)

        top.blendMode = BlendMode.Add
        assertEquals(BlendMode.Add, inheriting.globalBlendMode)
        assertEquals(BlendMode.Normal, normal.globalBlendMode)

        top.blendMode = BlendMode.Inherit
        assertEquals(BlendMode.Normal, inheriting.globalBlendMode)
    }

    @Test
    fun blendModeIsInheritedThroughRenderGroups() {
        val child = Container()
        val group = Container {
            makeRenderGroup()
            children = [child]
        }
        val top = Container { children = [group] }
        assertEquals(BlendMode.Normal, child.globalBlendMode)

        top.blendMode = BlendMode.Add

        assertEquals(BlendMode.Add, child.globalBlendMode)
    }

    @Test
    fun blendModeFollowsTheParent() {
        val child = Container()
        val additive = Container { blendMode = BlendMode.Add }
        additive.add(child)
        assertEquals(BlendMode.Add, child.globalBlendMode)

        additive.remove(child, disposeImmediately = false)

        assertEquals(BlendMode.Normal, child.globalBlendMode)
    }
}
