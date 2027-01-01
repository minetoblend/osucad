// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2027 Marvin Schürz

package com.osucad.framework.graphics.effects

import com.osucad.framework.graphics.BlendMode
import com.osucad.framework.graphics.Box
import com.osucad.framework.graphics.Container
import com.osucad.framework.graphics.layout.LayoutSize
import com.osucad.framework.graphics.shapes.RoundedCornerShape
import com.osucad.framework.math.Color4
import com.osucad.framework.math.Vector2
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class BorderTest {
    private val renderer = QuadRecorder()

    private val red = Color4(1f, 0f, 0f, 1f)

    private fun box() = Box { size = LayoutSize.Fixed(10f, 10f) }

    private fun bordered() = Container {
        position = Vector2(10f, 20f)
        size = LayoutSize.Fixed(100f, 40f)
        effects = [Border(RoundedCornerShape(5f), width = 2f, color = red)]
        children = [box()]
    }

    @Test
    fun borderIsDrawnAfterTheChildren() {
        val group = Container { children = [bordered(), box()] }.makeRenderGroup()
        val quads = renderer.drawnQuads(group)

        assertEquals([false, true, false], quads.map { it.isBorder })
        assertEquals(1, renderer.drawCalls)

        val border = quads[1]
        assertEquals(Vector2(10f, 20f), border.topLeft)
        assertEquals(Vector2(110f, 60f), border.bottomRight)
        assertEquals(Vector2(100f, 40f), border.maskSize)
        assertEquals(2f, border.borderWidth)
        assertEquals(red.toAbgr(), border.abgr)
    }

    @Test
    fun borderDoesNotClipTheChildren() {
        val group = Container { children = [bordered()] }.makeRenderGroup()

        assertEquals(0, renderer.drawnQuads(group).first().maskIndex)
    }

    @Test
    fun childrenKeepTheMaskOfTheClip() {
        val shape = RoundedCornerShape(5f)
        val container = bordered().apply { effects = [Clip(shape), Border(shape, width = 2f)] }
        val group = Container { children = [container] }.makeRenderGroup()
        val [child, border] = renderer.drawnQuads(group)

        assertNotEquals(0, child.maskIndex)
        assertNotEquals(child.maskIndex, border.maskIndex)
        assertEquals(0f, child.borderWidth)
        assertEquals(2f, border.borderWidth)
    }

    @Test
    fun emptyContainerHasABorder() {
        val container = bordered().apply { children = [] }
        val group = Container { children = [container] }.makeRenderGroup()

        assertEquals([true], renderer.drawnQuads(group).map { it.isBorder })
    }

    @Test
    fun movingAndResizingUpdatesTheBorder() {
        val container = bordered()
        val group = Container { children = [container] }.makeRenderGroup()
        renderer.drawnQuads(group)

        container.position = Vector2(50f, 20f)
        container.size = LayoutSize.Fixed(200f, 60f)

        val border = renderer.drawnQuads(group).last()
        assertEquals(true, border.isBorder)
        assertEquals(Vector2(50f, 20f), border.topLeft)
        assertEquals(Vector2(250f, 80f), border.bottomRight)
        assertEquals(Vector2(200f, 60f), border.maskSize)
    }

    @Test
    fun borderFadesWithTheDrawable() {
        val container = bordered()
        val group = Container { children = [container] }.makeRenderGroup()
        renderer.drawnQuads(group)

        container.alpha = 0.5f
        assertEquals(Color4(0.5f, 0f, 0f, 0.5f).toAbgr(), renderer.drawnQuads(group).last().abgr)
    }

    @Test
    fun borderInheritsTheBlendMode() {
        val root = Container { children = [bordered()] }
        val group = root.makeRenderGroup()
        root.blendMode = BlendMode.Add

        assertEquals(Color4(1f, 0f, 0f, 0f).toAbgr(), renderer.drawnQuads(group).last().abgr)
    }
}
