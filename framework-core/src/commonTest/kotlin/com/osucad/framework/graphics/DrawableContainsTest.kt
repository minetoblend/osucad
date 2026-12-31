// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics

import com.osucad.framework.graphics.layout.LayoutSize
import com.osucad.framework.math.Vector2
import com.osucad.framework.math.assertAlmostEquals
import com.osucad.framework.math.degrees
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DrawableContainsTest {
    @Test
    fun positionAndSize() {
        val drawable = Container {
            position = Vector2(100f, 50f)
            size = LayoutSize.Fixed(20f, 10f)
        }

        assertTrue(Vector2(110f, 55f) in drawable)
        assertFalse(Vector2(99f, 55f) in drawable)
        assertFalse(Vector2(121f, 55f) in drawable)
        assertFalse(Vector2(110f, 49f) in drawable)
        assertFalse(Vector2(110f, 61f) in drawable)
    }

    @Test
    fun edgesAreInside() {
        val drawable = Container { size = LayoutSize.Fixed(20f, 10f) }

        assertTrue(Vector2(0f, 0f) in drawable)
        assertTrue(Vector2(20f, 10f) in drawable)
    }

    @Test
    fun scaleAndOrigin() {
        val drawable = Container {
            position = Vector2(100f, 100f)
            size = LayoutSize.Fixed(20f, 20f)
            scale = Vector2(2f, 1f)
            origin = Vector2.Center
        }

        // covers 80..120 horizontally and 90..110 vertically
        assertTrue(Vector2(81f, 91f) in drawable)
        assertTrue(Vector2(119f, 109f) in drawable)
        assertFalse(Vector2(79f, 100f) in drawable)
        assertFalse(Vector2(100f, 111f) in drawable)
    }

    @Test
    fun negativeScale() {
        val drawable = Container {
            size = LayoutSize.Fixed(20f, 10f)
            scale = Vector2(-1f, 1f)
        }

        assertTrue(Vector2(-10f, 5f) in drawable)
        assertFalse(Vector2(10f, 5f) in drawable)
    }

    @Test
    fun rotationUsesTheActualShapeInsteadOfItsBounds() {
        val drawable = Container {
            size = LayoutSize.Fixed(100f, 100f)
            origin = Vector2.Center
            rotation = 45.degrees
        }

        // the corners reach out to about 70.7 on each axis
        assertTrue(Vector2(70f, 0f) in drawable)
        assertTrue(Vector2(0f, -70f) in drawable)
        assertFalse(Vector2(45f, 45f) in drawable)
    }

    @Test
    fun parentTransformsAreIncluded() {
        val child = Container {
            position = Vector2(10f, 0f)
            size = LayoutSize.Fixed(10f, 10f)
        }
        Container {
            position = Vector2(100f, 100f)
            scale = Vector2(2f, 2f)
            rotation = 90.degrees
            children = [child]
        }

        // local (10..20, 0..10) ends up at x = 80..100, y = 120..140
        assertTrue(Vector2(90f, 130f) in child)
        assertFalse(Vector2(130f, 110f) in child)
        assertFalse(Vector2(15f, 5f) in child)
    }

    @Test
    fun positionsAreInScreenSpaceInsideOfRenderGroups() {
        val child = Container { size = LayoutSize.Fixed(10f, 10f) }
        Container {
            makeRenderGroup()
            position = Vector2(100f, 100f)
            children = [child]
        }

        assertTrue(Vector2(105f, 105f) in child)
        assertFalse(Vector2(5f, 5f) in child)
    }

    @Test
    fun followsAMovingParent() {
        val child = Container { size = LayoutSize.Fixed(10f, 10f) }
        val parent = Container { children = [child] }
        assertTrue(Vector2(5f, 5f) in child)

        parent.x = 100f

        assertFalse(Vector2(5f, 5f) in child)
        assertTrue(Vector2(105f, 5f) in child)
    }

    @Test
    fun scaledToZeroContainsNothing() {
        val drawable = Container {
            position = Vector2(100f, 100f)
            size = LayoutSize.Fixed(10f, 10f)
        }

        for (scale in listOf(Vector2(0f, 0f), Vector2(0f, 1f), Vector2(1f, 0f))) {
            drawable.scale = scale

            assertFalse(Vector2(100f, 100f) in drawable, "own position with scale $scale")
            assertFalse(Vector2(105f, 105f) in drawable, "scale $scale")
        }
    }

    @Test
    fun convertingBetweenSpaces() {
        val a = Container {
            position = Vector2(10f, 20f)
            scale = Vector2(2f, 2f)
        }
        val b = Container {
            position = Vector2(-30f, 5f)
            rotation = 90.degrees
        }
        val point = Vector2(3f, 4f)

        assertAlmostEquals(Vector2(16f, 28f), a.toScreenSpace(point))
        assertAlmostEquals(point, a.toLocalSpace(a.toScreenSpace(point)))
        assertAlmostEquals(b.toLocalSpace(Vector2(16f, 28f)), a.toSpaceOfOtherDrawable(point, b))
        assertAlmostEquals(Vector2(23f, -46f), a.toSpaceOfOtherDrawable(point, b))
    }

    @Test
    fun shearedShape() {
        val drawable = Container { size = LayoutSize.Fixed(100f, 100f) }
        assertFalse(Vector2(-40f, 90f) in drawable)

        drawable.shear = Vector2(0.5f, 0f)

        // at y = 90 it covers -45..55
        assertTrue(Vector2(-40f, 90f) in drawable)
        assertFalse(Vector2(60f, 90f) in drawable)
    }
}
