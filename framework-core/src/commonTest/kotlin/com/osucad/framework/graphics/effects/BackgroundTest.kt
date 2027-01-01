// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2027 Marvin Schürz

package com.osucad.framework.graphics.effects

import com.osucad.framework.graphics.Box
import com.osucad.framework.graphics.Container
import com.osucad.framework.graphics.layout.LayoutSize
import com.osucad.framework.graphics.shapes.RoundedCornerShape
import com.osucad.framework.graphics.shapes.SquareShape
import com.osucad.framework.math.Color4
import com.osucad.framework.math.Vector2
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class BackgroundTest {
    private val renderer = QuadRecorder()

    private val red = Color4(1f, 0f, 0f, 1f)

    private fun container(vararg effects: Effect) = Container {
        position = Vector2(10f, 20f)
        size = LayoutSize.Fixed(100f, 40f)
        this.effects = effects.toList()
        children = [Box { size = LayoutSize.Fixed(10f, 10f) }]
    }

    @Test
    fun backgroundIsDrawnBehindTheChildren() {
        val group = Container { children = [container(Background(red))] }.makeRenderGroup()
        val [background, child] = renderer.drawnQuads(group)

        assertEquals(1, renderer.drawCalls)
        assertEquals(Vector2(10f, 20f), background.topLeft)
        assertEquals(Vector2(110f, 60f), background.bottomRight)
        assertEquals(red.toAbgr(), background.abgr)
        assertEquals(Vector2(20f, 30f), child.bottomRight)
    }

    @Test
    fun squareBackgroundNeedsNoMask() {
        val group = Container { children = [container(Background(red))] }.makeRenderGroup()

        assertEquals([0, 0], renderer.drawnQuads(group).map { it.maskIndex })
    }

    @Test
    fun roundedBackgroundDoesNotClipTheChildren() {
        val group = Container {
            children = [container(Background(red, RoundedCornerShape(5f)))]
        }.makeRenderGroup()
        val [background, child] = renderer.drawnQuads(group)

        assertNotEquals(0, background.maskIndex)
        assertEquals(5f, background.maskRadius)
        assertEquals(0, child.maskIndex)
    }

    @Test
    fun squareBackgroundInsideOfAClipUsesTheMaskOfTheClip() {
        val container = container(Clip(RoundedCornerShape(5f)), Background(red))
        val group = Container { children = [container] }.makeRenderGroup()
        renderer.drawnQuads(group)

        container.size = LayoutSize.Fixed(200f, 60f)

        val [background, child] = renderer.drawnQuads(group)
        assertNotEquals(0, background.maskIndex)
        assertEquals(child.maskIndex, background.maskIndex)
        assertEquals(Vector2(200f, 60f), background.maskSize)
        assertEquals(5f, background.maskRadius)
        assertEquals(Vector2(210f, 80f), background.bottomRight)
    }

    @Test
    fun allEffectsTogether() {
        val container = container(
            Background(red, RoundedCornerShape(8f)),
            Clip(RoundedCornerShape(5f)),
            Border(RoundedCornerShape(3f), width = 2f),
        )
        val group = Container { children = [container] }.makeRenderGroup()
        assertEquals([8f, 5f, 3f], renderer.drawnQuads(group).map { it.maskRadius })

        container.size = LayoutSize.Fixed(200f, 60f)

        val quads = renderer.drawnQuads(group)
        assertEquals([8f, 5f, 3f], quads.map { it.maskRadius })
        assertEquals([0f, 0f, 2f], quads.map { it.borderWidth })
        for (quad in quads)
            assertEquals(Vector2(200f, 60f), quad.maskSize)
        assertEquals(1, renderer.drawCalls)
    }

    @Test
    fun squareClipAndBorderHaveAMaskWithoutRadius() {
        val container = container(Clip(), Border(SquareShape, width = 2f))
        val group = Container { children = [container] }.makeRenderGroup()
        val quads = renderer.drawnQuads(group)

        for (quad in quads) {
            assertNotEquals(0, quad.maskIndex)
            assertEquals(Vector2(100f, 40f), quad.maskSize)
            assertEquals(0f, quad.maskRadius)
        }
    }
}
