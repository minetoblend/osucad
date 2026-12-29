// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics

import com.osucad.framework.math.Vector2
import com.osucad.framework.math.almostEquals
import com.osucad.framework.math.degrees
import kotlin.test.Test
import kotlin.test.assertTrue

private fun assertVec(expected: Vector2, actual: Vector2) {
    assertTrue(expected almostEquals actual, "expected $expected but was $actual")
}

class DrawableTransformTest {
    @Test
    fun topLeftIsAtPositionByDefault() {
        val drawable = Container {
            position = Vector2(30f, 40f)
            size = Vector2(100f, 50f)
            scale = Vector2(2f, 3f)
            rotation = 90.degrees
        }

        assertVec(Vector2(30f, 40f), drawable.localTransform.transformPoint(0f, 0f))
    }

    @Test
    fun originStaysAtPosition() {
        val drawable = Container {
            position = Vector2(300f, 200f)
            size = Vector2(100f, 50f)
            origin = Vector2(0.5f, 0.5f)
            scale = Vector2(2f, 3f)
            rotation = 30.degrees
        }

        assertVec(Vector2(300f, 200f), drawable.localTransform.transformPoint(50f, 25f))
    }

    @Test
    fun originFollowsSize() {
        val drawable = Container {
            size = Vector2(100f, 50f)
            origin = Vector2(1f, 1f)
        }
        assertVec(Vector2(-100f, -50f), drawable.localTransform.transformPoint(0f, 0f))

        drawable.size = Vector2(20f, 10f)
        assertVec(Vector2(-20f, -10f), drawable.localTransform.transformPoint(0f, 0f))
    }

    @Test
    fun scaleIsAppliedBeforeRotation() {
        val drawable = Container {
            scale = Vector2(2f, 1f)
            rotation = 90.degrees
        }

        assertVec(Vector2(0f, 20f), drawable.localTransform.transformPoint(10f, 0f))
        assertVec(Vector2(-10f, 0f), drawable.localTransform.transformPoint(0f, 10f))
    }

    @Test
    fun globalTransformIncludesParents() {
        val child = Container { position = Vector2(10f, 0f) }
        val parent = Container {
            position = Vector2(100f, 0f)
            rotation = 90.degrees
        }
        parent.add(child)

        assertVec(Vector2(100f, 10f), child.globalTransform.transformPoint(0f, 0f))
    }

    @Test
    fun screenSpaceDrawQuadCoversTheScaledSize() {
        val child = Container {
            position = Vector2(5f, 5f)
            size = Vector2(10f, 20f)
        }
        val parent = Container {
            position = Vector2(100f, 100f)
            scale = Vector2(2f, 2f)
        }
        parent.add(child)

        val quad = child.screenSpaceDrawQuad
        assertVec(Vector2(110f, 110f), quad.topLeft)
        assertVec(Vector2(130f, 110f), quad.topRight)
        assertVec(Vector2(130f, 150f), quad.bottomRight)
        assertVec(Vector2(110f, 150f), quad.bottomLeft)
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

        assertVec(Vector2(1111f, 2222f), child.groupTransform.transformPoint(0f, 0f))

        groupRoot.makeRenderGroup()

        assertVec(Vector2(11f, 22f), child.groupTransform.transformPoint(0f, 0f))
        assertVec(Vector2(1111f, 2222f), child.globalTransform.transformPoint(0f, 0f))
    }
}
