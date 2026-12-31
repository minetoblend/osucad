// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics

import com.osucad.framework.graphics.layout.LayoutSize
import com.osucad.framework.math.Color4
import com.osucad.framework.math.Matrix
import com.osucad.framework.math.Vector2
import com.osucad.framework.math.assertAlmostEquals
import com.osucad.framework.math.degrees
import kotlin.test.Test
import kotlin.test.assertEquals

private val Matrix.topLeft get() = transformPoint(0f, 0f)

/** All of these read a cached value first, change something, and check that the next read is up to date. */
class DrawableInvalidationTest {
    @Test
    fun ownTransformProperties() {
        val drawable = Container { size = LayoutSize.Fixed(10f, 10f) }
        fun corner() = drawable.groupSpaceDrawQuad.bottomRight
        assertAlmostEquals(Vector2(10f, 10f), corner())

        drawable.position = Vector2(100f, 0f)
        assertAlmostEquals(Vector2(110f, 10f), corner())

        drawable.scale = Vector2(2f, 3f)
        assertAlmostEquals(Vector2(120f, 30f), corner())

        drawable.rotation = 90.degrees
        assertAlmostEquals(Vector2(70f, 20f), corner())

        drawable.origin = Vector2(1f, 1f)
        assertAlmostEquals(Vector2(100f, 0f), corner())
    }

    @Test
    fun sizeUpdatesQuadsAndOrigin() {
        val drawable = Container {
            size = LayoutSize.Fixed(10f, 10f)
            origin = Vector2(0.5f, 0.5f)
        }
        assertAlmostEquals(Vector2(-5f, -5f), drawable.groupSpaceDrawQuad.topLeft)
        assertAlmostEquals(Vector2(-5f, -5f), drawable.screenSpaceDrawQuad.topLeft)

        drawable.size = LayoutSize.Fixed(20f, 40f)

        assertAlmostEquals(Vector2(-10f, -20f), drawable.groupSpaceDrawQuad.topLeft)
        assertAlmostEquals(Vector2(10f, 20f), drawable.groupSpaceDrawQuad.bottomRight)
        assertAlmostEquals(Vector2(-10f, -20f), drawable.screenSpaceDrawQuad.topLeft)
        assertAlmostEquals(Vector2(10f, 20f), drawable.screenSpaceDrawQuad.bottomRight)
    }

    @Test
    fun cachedTransformsAreIndependent() {
        val first = Container { position = Vector2(1f, 1f) }
        val second = Container { position = Vector2(2f, 2f) }

        val group = first.groupTransform
        val global = first.globalTransform
        second.groupTransform
        second.globalTransform

        assertAlmostEquals(Vector2(1f, 1f), group.topLeft)
        assertAlmostEquals(Vector2(1f, 1f), global.topLeft)
    }

    @Test
    fun readingAChildDoesNotChangeTheParent() {
        val child = Container { position = Vector2(1f, 1f) }
        val parent = Container { position = Vector2(10f, 10f) }
        parent.add(child)

        assertAlmostEquals(Vector2(11f, 11f), child.groupTransform.topLeft)
        assertAlmostEquals(Vector2(11f, 11f), child.globalTransform.topLeft)
        assertAlmostEquals(Vector2(10f, 10f), parent.groupTransform.topLeft)
        assertAlmostEquals(Vector2(10f, 10f), parent.globalTransform.topLeft)
    }

    @Test
    fun movingAnAncestorReachesAllDescendants() {
        val child = Container { position = Vector2(1f, 1f) }
        val middle = Container { position = Vector2(10f, 10f) }
        val top = Container { position = Vector2(100f, 100f) }
        middle.add(child)
        top.add(middle)
        assertAlmostEquals(Vector2(111f, 111f), child.globalTransform.topLeft)
        assertAlmostEquals(Vector2(111f, 111f), child.screenSpaceDrawQuad.topLeft)

        top.position = Vector2(200f, 300f)

        assertAlmostEquals(Vector2(211f, 311f), child.groupTransform.topLeft)
        assertAlmostEquals(Vector2(211f, 311f), child.globalTransform.topLeft)
        assertAlmostEquals(Vector2(211f, 311f), child.screenSpaceDrawQuad.topLeft)
    }

    @Test
    fun resizingAParentWithOriginMovesItsChildren() {
        val child = Container()
        val parent = Container {
            size = LayoutSize.Fixed(10f, 10f)
            origin = Vector2(1f, 1f)
        }
        parent.add(child)
        assertAlmostEquals(Vector2(-10f, -10f), child.globalTransform.topLeft)

        parent.size = LayoutSize.Fixed(50f, 50f)

        assertAlmostEquals(Vector2(-50f, -50f), child.globalTransform.topLeft)
    }

    @Test
    fun changingTheParentReachesAllDescendants() {
        val child = Container { position = Vector2(1f, 1f) }
        val middle = Container { position = Vector2(10f, 10f) }
        val first = Container { position = Vector2(100f, 100f) }
        val second = Container {
            position = Vector2(200f, 200f)
            color = Color4(0.5f, 1f, 1f, 1f)
        }
        middle.add(child)
        first.add(middle)
        assertAlmostEquals(Vector2(111f, 111f), child.globalTransform.topLeft)
        assertEquals(Color4.White, child.globalColorAlpha)

        first.remove(middle, disposeImmediately = false)
        assertAlmostEquals(Vector2(11f, 11f), child.globalTransform.topLeft)

        second.add(middle)
        assertAlmostEquals(Vector2(211f, 211f), child.groupTransform.topLeft)
        assertAlmostEquals(Vector2(211f, 211f), child.globalTransform.topLeft)
        assertEquals(Color4(0.5f, 1f, 1f, 1f), child.groupColorAlpha)
        assertEquals(Color4(0.5f, 1f, 1f, 1f), child.globalColorAlpha)
    }

    @Test
    fun changingAColorReachesAllDescendants() {
        val child = Container { color = Color4(1f, 0.5f, 1f, 1f) }
        val middle = Container()
        val top = Container()
        middle.add(child)
        top.add(middle)
        assertEquals(Color4(1f, 0.5f, 1f, 1f), child.groupColorAlpha)
        assertEquals(Color4(1f, 0.5f, 1f, 1f), child.globalColorAlpha)

        top.color = Color4(1f, 0.5f, 1f, 0.5f)

        assertEquals(Color4(1f, 0.25f, 1f, 0.5f), child.groupColorAlpha)
        assertEquals(Color4(1f, 0.25f, 1f, 0.5f), child.globalColorAlpha)
    }

    @Test
    fun makingARenderGroupUpdatesAllDescendants() {
        val child = Container { position = Vector2(1f, 1f) }
        val middle = Container { position = Vector2(10f, 10f) }
        val root = Container {
            position = Vector2(100f, 100f)
            color = Color4(1f, 1f, 1f, 0.5f)
        }
        middle.add(child)
        root.add(middle)
        assertAlmostEquals(Vector2(111f, 111f), child.groupSpaceDrawQuad.topLeft)
        assertEquals(Color4(1f, 1f, 1f, 0.5f), child.groupColorAlpha)

        root.makeRenderGroup()

        assertAlmostEquals(Vector2(11f, 11f), child.groupSpaceDrawQuad.topLeft)
        assertAlmostEquals(Vector2(111f, 111f), child.screenSpaceDrawQuad.topLeft)
        assertEquals(Color4.White, child.groupColorAlpha)
        assertEquals(Color4(1f, 1f, 1f, 0.5f), child.globalColorAlpha)
    }

    @Test
    fun movingARenderGroupOnlyChangesGlobalValues() {
        val child = Container { position = Vector2(1f, 1f) }
        val root = Container { position = Vector2(100f, 100f) }
        val outer = Container { position = Vector2(1000f, 1000f) }
        root.add(child)
        outer.add(root)
        outer.makeRenderGroup()
        val group = root.makeRenderGroup()
        assertAlmostEquals(Vector2(1101f, 1101f), child.globalTransform.topLeft)
        assertAlmostEquals(Vector2(1100f, 1100f), group.transform.topLeft)

        root.position = Vector2(200f, 200f)
        outer.position = Vector2(3000f, 3000f)

        assertAlmostEquals(Vector2(1f, 1f), child.groupTransform.topLeft)
        assertAlmostEquals(Vector2(3201f, 3201f), child.globalTransform.topLeft)
        assertAlmostEquals(Vector2(3200f, 3200f), group.transform.topLeft)
    }
}
