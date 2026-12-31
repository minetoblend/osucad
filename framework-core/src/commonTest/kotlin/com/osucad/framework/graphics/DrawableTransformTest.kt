// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics

import com.osucad.framework.graphics.layout.LayoutSize
import com.osucad.framework.math.Vector2
import com.osucad.framework.math.assertAlmostEquals
import com.osucad.framework.math.degrees
import kotlin.test.Test

class DrawableTransformTest {
    @Test
    fun topLeftIsAtPositionByDefault() {
        val drawable = Container {
            position = Vector2(30f, 40f)
            size = LayoutSize.Fixed(100f, 50f)
            scale = Vector2(2f, 3f)
            rotation = 90.degrees
        }

        assertAlmostEquals(Vector2(30f, 40f), drawable.groupTransform.transformPoint(0f, 0f))
    }

    @Test
    fun originStaysAtPosition() {
        val drawable = Container {
            position = Vector2(300f, 200f)
            size = LayoutSize.Fixed(100f, 50f)
            origin = Vector2(0.5f, 0.5f)
            scale = Vector2(2f, 3f)
            rotation = 30.degrees
        }

        assertAlmostEquals(Vector2(300f, 200f), drawable.groupTransform.transformPoint(50f, 25f))
    }

    @Test
    fun originFollowsSize() {
        val drawable = Container {
            size = LayoutSize.Fixed(100f, 50f)
            origin = Vector2(1f, 1f)
        }
        assertAlmostEquals(Vector2(-100f, -50f), drawable.groupTransform.transformPoint(0f, 0f))

        drawable.size = LayoutSize.Fixed(20f, 10f)
        assertAlmostEquals(Vector2(-20f, -10f), drawable.groupTransform.transformPoint(0f, 0f))
    }

    @Test
    fun scaleIsAppliedBeforeRotation() {
        val drawable = Container {
            scale = Vector2(2f, 1f)
            rotation = 90.degrees
        }

        assertAlmostEquals(Vector2(0f, 20f), drawable.groupTransform.transformPoint(10f, 0f))
        assertAlmostEquals(Vector2(-10f, 0f), drawable.groupTransform.transformPoint(0f, 10f))
    }

    @Test
    fun globalTransformIncludesParents() {
        val child = Container { position = Vector2(10f, 0f) }
        val parent = Container {
            position = Vector2(100f, 0f)
            rotation = 90.degrees
        }
        parent.add(child)

        assertAlmostEquals(Vector2(100f, 10f), child.globalTransform.transformPoint(0f, 0f))
    }

    @Test
    fun screenSpaceDrawQuadCoversTheScaledSize() {
        val child = Container {
            position = Vector2(5f, 5f)
            size = LayoutSize.Fixed(10f, 20f)
        }
        val parent = Container {
            position = Vector2(100f, 100f)
            scale = Vector2(2f, 2f)
        }
        parent.add(child)

        val quad = child.screenSpaceDrawQuad
        assertAlmostEquals(Vector2(110f, 110f), quad.topLeft)
        assertAlmostEquals(Vector2(130f, 110f), quad.topRight)
        assertAlmostEquals(Vector2(130f, 150f), quad.bottomRight)
        assertAlmostEquals(Vector2(110f, 150f), quad.bottomLeft)
    }

    @Test
    fun groupTransformStopsAtRenderGroupRoot() {
        val child = Container { position = Vector2(1f, 2f) }
        val inner = Container { position = Vector2(10f, 20f) }
        val groupRoot = Container { position = Vector2(100f, 200f) }
        val outer = Container { position = Vector2(1000f, 2000f) }
        inner.add(child)
        groupRoot.add(inner)
        outer.add(groupRoot)

        assertAlmostEquals(Vector2(1111f, 2222f), child.groupTransform.transformPoint(0f, 0f))

        groupRoot.makeRenderGroup()

        assertAlmostEquals(Vector2(11f, 22f), child.groupTransform.transformPoint(0f, 0f))
        assertAlmostEquals(Vector2(1111f, 2222f), child.globalTransform.transformPoint(0f, 0f))
    }

    @Test
    fun positiveShearLeansToTheRight() {
        val drawable = Container {
            position = Vector2(10f, 20f)
            shear = Vector2(0.5f, 0f)
        }

        assertAlmostEquals(Vector2(10f, 20f), drawable.groupTransform.transformPoint(0f, 0f))
        assertAlmostEquals(Vector2(5f, 30f), drawable.groupTransform.transformPoint(0f, 10f))

        drawable.shear = Vector2(0f, 0.5f)
        assertAlmostEquals(Vector2(20f, 15f), drawable.groupTransform.transformPoint(10f, 0f))
    }

    @Test
    fun shearIsAppliedBetweenScaleAndRotation() {
        val drawable = Container {
            scale = Vector2(2f, 3f)
            shear = Vector2(0.5f, 0f)
            rotation = 90.degrees
        }

        // (1, 1) is scaled to (2, 3), sheared to (0.5, 3), then rotated
        assertAlmostEquals(Vector2(-3f, 0.5f), drawable.groupTransform.transformPoint(1f, 1f))
    }

    @Test
    fun originStaysAtPositionWithShear() {
        val drawable = Container {
            position = Vector2(100f, 100f)
            size = LayoutSize.Fixed(10f, 20f)
            origin = Vector2.Center
            shear = Vector2(0.5f, 0.2f)
        }

        assertAlmostEquals(Vector2(100f, 100f), drawable.groupTransform.transformPoint(5f, 10f))
    }
}
