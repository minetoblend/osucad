// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics.layout

import com.osucad.framework.graphics.Box
import com.osucad.framework.graphics.Column
import com.osucad.framework.graphics.Container
import com.osucad.framework.graphics.Insets
import com.osucad.framework.graphics.Row
import com.osucad.framework.graphics.layout.Dimension.Fixed
import com.osucad.framework.math.Vector2
import com.osucad.framework.math.degrees
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class LayoutTest {
    @Test
    fun testWrap() {
        val root = Container {
            width = Wrap
            height = Wrap
            add(node(100f, 20f))
            add(node(50f, 80f))
        }

        val result = root.measure(Constraints(maxWidth = 300f, maxHeight = 200f))
        assertEquals(Vector2(100f, 80f), result)
    }

    @Test
    fun testFillInsideWrap() {
        val root = Container {
            width = Wrap
            height = Wrap
            add(node(100f, 20f))
            add(node(50f, 80f))
            add(node(Fill, Fixed(10f)))

        }

        val result = root.measure(Constraints(maxWidth = 300f, maxHeight = 200f))
        assertEquals(Vector2(300f, 80f), result)
    }

    @Test
    fun testRow() {
        Row().run {
            width = Wrap
            height = Wrap
            add(node(50f, 20f))
            add(node(Fill, Fixed(10f)))
            add(node(80f, 80f))

            measure(Constraints(maxWidth = 300f, maxHeight = 200f))
            assertEquals([0f, 50f, 220f], children.map { it.layoutPosition!!.x })
        }

        Row().run {
            width = Wrap
            height = Wrap
            add(node(50f, 20f))
            add(node(Fill, Fixed(10f)))
            add(node(Fill, Fixed(80f)))
            add(node(50f, 20f))

            measure(Constraints(maxWidth = 300f, maxHeight = 200f))
            assertEquals([0f, 50f, 150f, 250f], children.map { it.layoutPosition!!.x })
        }

        Row().run {
            width = Wrap
            height = Wrap
            add(node(200f, 20f))
            add(node(Fill, Fixed(10f)))
            add(node(200f, 20f))

            measure(Constraints(maxWidth = 300f, maxHeight = 200f))
            assertEquals([0f, 200f, 200f], children.map { it.layoutPosition!!.x })
        }
    }

    @Test
    fun testColumn() {
        Column().run {
            width = Wrap
            height = Wrap
            add(node(20f, 50f))
            add(node(Fixed(10f), Fill))
            add(node(80f, 80f))

            measure(Constraints(maxWidth = 200f, maxHeight = 300f))
            assertEquals([0f, 50f, 220f], children.map { it.layoutPosition!!.y })
        }

        Column().run {
            width = Wrap
            height = Wrap
            add(node(20f, 50f))
            add(node(Fixed(10f), Fill))
            add(node(Fixed(80f), Fill))
            add(node(20f, 50f))

            measure(Constraints(maxWidth = 200f, maxHeight = 300f))
            assertEquals([0f, 50f, 150f, 250f], children.map { it.layoutPosition!!.y })
        }

        Column().run {
            width = Wrap
            height = Wrap
            add(node(20f, 200f))
            add(node(Fixed(10f), Fill))
            add(node(20f, 200f))

            measure(Constraints(maxWidth = 200f, maxHeight = 300f))
            assertEquals([0f, 200f, 200f], children.map { it.layoutPosition!!.y })
        }
    }

    @Test
    fun testLayoutInvalidation() {
        Row().run {
            width = Wrap
            height = Wrap
            add(node(50f, 20f))
            add(node(Fill, Fixed(10f)))
            add(node(80f, 20f))

            measure(Constraints(maxWidth = 300f, maxHeight = 200f))
            assertEquals([50f, 170f, 80f], children.map { it.measuredSize.x })

            children[0].width = Fixed(100f)

            updateLayout()
            assertEquals([100f, 120f, 80f], children.map { it.measuredSize.x })
        }
    }

    @Test
    fun testLayoutBoundary() {
        Row().run {
            width = Wrap
            height = Wrap

            val leaf = node(Fill, Fill)
            val inner = Container {
                width = Wrap
                height = Wrap

                add(leaf)
            }

            add(
                Container {
                    width = Fixed(100f)
                    height = Fixed(100f)

                    add(inner)
                },
            )

            measure(Constraints(maxWidth = 300f, maxHeight = 200f))
            assertEquals(Vector2(100f, 100f), inner.measuredSize)
            assertEquals(Vector2(100f, 100f), leaf.measuredSize)

            inner.width = Fixed(50f)
            updateLayout()
            assertEquals(Vector2(50f, 100f), inner.measuredSize)
            assertEquals(Vector2(50f, 100f), leaf.measuredSize)
        }
    }

    @Test
    fun testMeasureCount() {
        var measureCount = 0

        class CountingContainer : Container() {
            override fun measureContent(constraints: Constraints): Vector2 {
                measureCount++
                return super.measureContent(constraints)
            }
        }

        class CountingRow : Row() {
            override fun measureContent(constraints: Constraints): Vector2 {
                measureCount++
                return super.measureContent(constraints)
            }
        }

        CountingContainer().run {
            width = Wrap
            height = Wrap

            var lastLeaf: LayoutNode? = null

            repeat(50) {
                add(
                    CountingContainer().apply {
                        width = Fixed(50f)
                        height = Fixed(50f)

                        repeat(10) {
                            add(
                                CountingRow().apply {
                                    width = Wrap
                                    height = Wrap

                                    repeat(5) {
                                        add(node(10f, 10f).also { lastLeaf = it })
                                    }
                                },
                            )
                        }
                    },
                )
            }

            measure(Constraints(maxWidth = 300f, maxHeight = 200f))
            measureCount = 0

            lastLeaf!!.width = Fixed(20f)
            updateLayout()

            assertEquals(2, measureCount)
        }
    }

    @Test
    fun testLayoutInvalidatesDrawQuad() {
        val leaf = Box { size = Fill }

        val container = Container {
            size = Wrap
            children = [leaf]
        }

        container.measure(Constraints(maxWidth = 300f, maxHeight = 200f))

        val before = leaf.screenSpaceDrawQuad
        container.size = LayoutSize.Fixed(200f, 200f)
        container.updateLayout()
        val after = leaf.screenSpaceDrawQuad
        assertNotEquals(before, after)
    }

    @Test
    fun testSizeInvalidatesDrawSize() {
        val leaf = Box { size = Fill }

        val container = Container {
            size = Wrap
            children = [leaf]
        }

        container.measure(Constraints(maxWidth = 300f, maxHeight = 200f))

        val before = leaf.drawSize
        container.size = LayoutSize.Fixed(200f, 200f)
        val after = leaf.drawSize
        assertNotEquals(before, after)
    }

    @Test
    fun testRowPlacesDrawablesWithOriginCorrectly() {
        val leaf = Box {
            size = LayoutSize.Fixed(100f)
            origin = Center
        }

        val row = Row {
            children = [leaf]
        }

        row.measure(Constraints(maxWidth = 300f, maxHeight = 200f))
        assertEquals(row.screenSpaceDrawQuad.topLeft, leaf.screenSpaceDrawQuad.topLeft)
    }

    @Test
    fun testMoveChildBetweenContainers() {
        val leaf = Box { size = LayoutSize.Fixed(100f) }
        val row = Row {
            children = [
                node(100f, 100f),
                leaf,
                node(100f, 100f),
            ]
        }
        val container = Container {
            size = LayoutSize.Fixed(300f, 200f)
            children = [row]
        }

        row.measure(Constraints(maxWidth = 300f, maxHeight = 200f))
        container.measure(Constraints(maxWidth = 300f, maxHeight = 200f))

        assertNotEquals(Zero, leaf.drawPosition)

        row.remove(leaf, disposeImmediately = false)
        container.add(leaf)

        assertEquals(Zero, leaf.drawPosition)
    }

    @Test
    fun screenSpaceDrawQuadOfFillChildMatchesParent() {
        val leaf = Box {
            size = Fill
        }
        val container = Container {
            size = LayoutSize.Fixed(300f, 200f)
            children = [leaf]
        }
        container.measure(Constraints(maxWidth = 300f, maxHeight = 200f))

        assertEquals(container.screenSpaceDrawQuad, leaf.screenSpaceDrawQuad)

        container.size = LayoutSize.Fixed(200f, 100f)

        assertEquals(container.screenSpaceDrawQuad, leaf.screenSpaceDrawQuad)

        container.x += 100f
        container.rotation += 45.degrees

        assertEquals(container.screenSpaceDrawQuad, leaf.screenSpaceDrawQuad)
    }

    @Test
    fun screenSpaceDrawQuadInvalidatedBySiblings() {
        val leaf = Box {
            size = Fill
        }
        val sibling = Box {
            size = LayoutSize.Fixed(100f)
        }
        val container = Row {
            size = LayoutSize.Fixed(300f, 200f)
            children = [leaf, sibling]
        }
        container.measure(Constraints(maxWidth = 300f, maxHeight = 200f))

        val before = leaf.screenSpaceDrawQuad
        sibling.width = Fixed(200f)
        container.updateLayout()

        val after = leaf.screenSpaceDrawQuad
        assertNotEquals(before, after)
    }

    @Test
    fun dirtyNodeBehindBoundaryIsUpdatedOnAncestorRemeasure() {
        val leaf = node(10f, 10f)
        val fixed = Container { size = LayoutSize.Fixed(100f); children = [leaf] }
        val middle = Container { children = [fixed] }
        val root = Container { children = [middle] }
        root.measure(Constraints(maxWidth = 300f, maxHeight = 200f))

        leaf.width = Fixed(20f)
        root.add(node(5f, 5f))
        root.updateLayout()

        assertEquals(20f, leaf.measuredSize.x)
    }

    @Test
    fun spacingIsReservedBeforeFilling() {
        val row = Row {
            horizontalArrangement = Arrangement.spacedBy(10f)
            children = [node(50f, 20f), node(Fill, Fixed(20f)), node(50f, 20f)]
        }

        row.measure(Constraints(maxWidth = 300f, maxHeight = 200f))

        assertEquals([50f, 180f, 50f], row.children.map { it.measuredSize.x })
        assertEquals([0f, 60f, 250f], row.children.map { it.layoutPosition!!.x })
    }

    @Test
    fun wrappingRowIncludesTheSpacing() {
        val row = Row {
            horizontalArrangement = Arrangement.spacedBy(10f)
            children = [node(60f, 20f), node(60f, 20f), node(60f, 20f)]
        }

        row.measure(Constraints(maxWidth = 300f, maxHeight = 200f))

        assertEquals(200f, row.measuredSize.x)
    }

    /** The x positions of children with the given widths, in a 300 wide row. */
    private fun arrangedPositions(arrangement: Arrangement, vararg widths: Float): List<Float> {
        val row = Row {
            width = Fixed(300f)
            this.horizontalArrangement = arrangement
            children = widths.map { node(it, 20f) }
        }
        row.measure(Constraints(maxWidth = 300f, maxHeight = 200f))
        return row.children.map { it.layoutPosition!!.x }
    }

    @Test
    fun arrangementsDistributeTheFreeSpace() {
        assertEquals([0f, 60f, 120f], arrangedPositions(Arrangement.Start, 60f, 60f, 60f))
        assertEquals([60f, 120f, 180f], arrangedPositions(Arrangement.Center, 60f, 60f, 60f))
        assertEquals([120f, 180f, 240f], arrangedPositions(Arrangement.End, 60f, 60f, 60f))
        assertEquals([0f, 120f, 240f], arrangedPositions(Arrangement.SpaceBetween, 60f, 60f, 60f))
        assertEquals([30f, 120f, 210f], arrangedPositions(Arrangement.SpaceEvenly, 60f, 60f, 60f))
        assertEquals([20f, 120f, 220f], arrangedPositions(Arrangement.SpaceAround, 60f, 60f, 60f))
    }

    @Test
    fun arrangementsWithASingleChild() {
        assertEquals([0f], arrangedPositions(Arrangement.SpaceBetween, 60f))
        assertEquals([120f], arrangedPositions(Arrangement.SpaceEvenly, 60f))
        assertEquals([120f], arrangedPositions(Arrangement.SpaceAround, 60f))
    }

    @Test
    fun spacedChildrenAreAlignedAsAGroup() {
        fun positions(alignment: Alignment) =
            arrangedPositions(Arrangement.spacedBy(10f, alignment), 60f, 60f, 60f)

        assertEquals([0f, 70f, 140f], positions(Alignment.Start))
        assertEquals([50f, 120f, 190f], positions(Alignment.Middle))
        assertEquals([100f, 170f, 240f], positions(Alignment.End))
    }

    @Test
    fun overflowingChildrenBeginAtTheStart() {
        assertEquals([0f, 200f], arrangedPositions(Arrangement.Center, 200f, 200f))
        assertEquals([0f, 200f], arrangedPositions(Arrangement.End, 200f, 200f))
        assertEquals([0f, 200f], arrangedPositions(Arrangement.SpaceBetween, 200f, 200f))
    }

    @Test
    fun arrangementIgnoresTheOwnMargin() {
        val child = node(60f, 20f)
        val row = Row {
            width = Fill
            margin = Insets.of(10f)
            horizontalArrangement = Arrangement.End
            children = [child]
        }

        row.measure(Constraints(maxWidth = 300f, maxHeight = 200f))

        assertEquals(280f, row.measuredSize.x)
        assertEquals(220f, child.layoutPosition!!.x)
    }

    @Test
    fun changingTheArrangementOfAColumn() {
        val column = Column {
            height = Fixed(300f)
            children = [node(20f, 60f), node(20f, 60f)]
        }
        column.measure(Constraints(maxWidth = 200f, maxHeight = 300f))
        assertEquals([0f, 60f], column.children.map { it.layoutPosition!!.y })

        column.verticalArrangement = Arrangement.SpaceBetween
        column.updateLayout()

        assertEquals([0f, 240f], column.children.map { it.layoutPosition!!.y })
    }

    /** The widths that children with the given widths end up with, in a 300 wide row. */
    private fun measuredWidths(vararg widths: Dimension): List<Float> {
        val row = Row { children = widths.map { node(it, Fixed(20f)) } }
        row.measure(Constraints(maxWidth = 300f, maxHeight = 200f))
        return row.children.map { it.measuredSize.x }
    }

    @Test
    fun fillWeightsDivideTheRemainingSpace() {
        assertEquals([75f, 225f], measuredWidths(Dimension.Fill(1f), Dimension.Fill(3f)))
        assertEquals([50f, 100f, 150f], measuredWidths(Dimension.Fill(1f), Fixed(100f), Dimension.Fill(3f)))
        assertEquals([100f, 200f], measuredWidths(Dimension.Fill, Dimension.Fill(2f)))
    }

    @Test
    fun zeroFillWeights() {
        assertEquals([0f, 300f], measuredWidths(Dimension.Fill(0f), Dimension.Fill(1f)))
        assertEquals([150f, 150f], measuredWidths(Dimension.Fill(0f), Dimension.Fill(0f)))
    }

    @Test
    fun changingAFillWeightInAColumn() {
        val first = node(Fixed(20f), Dimension.Fill)
        val second = node(Fixed(20f), Dimension.Fill)
        val column = Column { children = [first, second] }
        column.measure(Constraints(maxWidth = 200f, maxHeight = 300f))
        assertEquals([150f, 150f], column.children.map { it.measuredSize.y })

        first.height = Dimension.Fill(2f)
        column.updateLayout()

        assertEquals([200f, 100f], column.children.map { it.measuredSize.y })
        assertEquals([0f, 200f], column.children.map { it.layoutPosition!!.y })
    }

    @Test
    fun rowAlignsItsChildrenVertically() {
        fun positions(alignment: Alignment): List<Vector2> {
            val row = Row {
                height = Fixed(200f)
                verticalAlignment = alignment
                children = [node(50f, 20f), node(50f, 60f)]
            }
            row.measure(Constraints(maxWidth = 300f, maxHeight = 200f))
            return row.children.map { it.layoutPosition!! }
        }

        assertEquals([Vector2(0f, 0f), Vector2(50f, 0f)], positions(Alignment.Start))
        assertEquals([Vector2(0f, 90f), Vector2(50f, 70f)], positions(Alignment.Middle))
        assertEquals([Vector2(0f, 180f), Vector2(50f, 140f)], positions(Alignment.End))
    }

    @Test
    fun columnAlignsItsChildrenHorizontally() {
        fun positions(alignment: Alignment): List<Vector2> {
            val column = Column {
                width = Fixed(200f)
                horizontalAlignment = alignment
                children = [node(20f, 50f), node(60f, 50f)]
            }
            column.measure(Constraints(maxWidth = 200f, maxHeight = 300f))
            return column.children.map { it.layoutPosition!! }
        }

        assertEquals([Vector2(0f, 0f), Vector2(0f, 50f)], positions(Alignment.Start))
        assertEquals([Vector2(90f, 0f), Vector2(70f, 50f)], positions(Alignment.Middle))
        assertEquals([Vector2(180f, 0f), Vector2(140f, 50f)], positions(Alignment.End))
    }

    @Test
    fun childrenLargerThanTheRowStickOutWhenAligned() {
        val row = Row {
            height = Fixed(200f)
            verticalAlignment = Alignment.Middle
            children = [node(50f, 240f)]
        }
        row.measure(Constraints(maxWidth = 300f, maxHeight = 200f))
        assertEquals(-20f, row.children.single().layoutPosition!!.y)

        row.verticalAlignment = Alignment.End
        row.updateLayout()

        assertEquals(-40f, row.children.single().layoutPosition!!.y)
    }

    @Test
    fun alignmentIncludesTheMargin() {
        val child = node(50f, 20f).apply { margin = Insets(top = 10f) }
        val row = Row {
            height = Fixed(200f)
            verticalAlignment = Alignment.Middle
            children = [child]
        }

        row.measure(Constraints(maxWidth = 300f, maxHeight = 200f))

        assertEquals(85f, child.layoutPosition!!.y)
        assertEquals(95f, child.screenSpaceDrawQuad.topLeft.y)
    }

    @Test
    fun marginIsOutsideOfTheDrawSize() {
        val box = node(100f, 50f).apply { margin = Insets(left = 1f, right = 2f, top = 3f, bottom = 4f) }
        val container = Container { children = [box] }

        container.measure(Constraints(maxWidth = 300f, maxHeight = 200f))

        assertEquals(Vector2(100f, 50f), box.drawSize)
        assertEquals(Vector2(103f, 57f), container.drawSize)
        assertEquals(Vector2(1f, 3f), box.screenSpaceDrawQuad.topLeft)
    }

    @Test
    fun marginIsOnlySubtractedOnceWhenMeasuringAgain() {
        val leaf = node(10f, 10f)
        val filled = Container {
            size = Fill
            margin = Insets.of(10f)
            children = [leaf]
        }
        val root = Container { children = [filled] }
        root.measure(Constraints(maxWidth = 300f, maxHeight = 200f))
        assertEquals(Vector2(280f, 180f), filled.measuredSize)

        leaf.width = Fixed(20f)
        root.updateLayout()

        assertEquals(20f, leaf.measuredSize.x)
        assertEquals(Vector2(280f, 180f), filled.measuredSize)
    }

    @Test
    fun changingTheMarginOfAFixedSizeMovesItAndItsSiblings() {
        val first = node(100f, 100f)
        val second = node(100f, 100f)
        val row = Row { children = [first, second] }
        row.measure(Constraints(maxWidth = 300f, maxHeight = 200f))
        assertEquals(Vector2(0f, 0f), first.screenSpaceDrawQuad.topLeft)
        assertEquals(Vector2(100f, 0f), second.screenSpaceDrawQuad.topLeft)

        first.margin = Insets.of(10f)
        row.updateLayout()

        assertEquals(Vector2(10f, 10f), first.screenSpaceDrawQuad.topLeft)
        assertEquals(Vector2(120f, 0f), second.screenSpaceDrawQuad.topLeft)
    }

    @Test
    fun negativeMarginOverlapsTheNextSibling() {
        val first = node(100f, 100f).apply { margin = Insets(right = -20f) }
        val second = node(100f, 100f)
        val row = Row { children = [first, second] }

        row.measure(Constraints(maxWidth = 300f, maxHeight = 200f))

        assertEquals(80f, second.layoutPosition!!.x)
        assertEquals(180f, row.measuredSize.x)
    }

    @Test
    fun filledDrawableWithNegativeMarginSticksOutOfItsParent() {
        val box = node(Fill, Fill).apply { margin = Insets.of(-10f) }
        val container = Container { children = [box] }

        container.measure(Constraints(maxWidth = 300f, maxHeight = 200f))

        assertEquals(Vector2(320f, 220f), box.measuredSize)
        assertEquals(Vector2(-10f, -10f), box.screenSpaceDrawQuad.topLeft)
    }

    @Test
    fun marginLargerThanTheAvailableSpaceLeavesNoSize() {
        val box = node(Fill, Fill).apply { margin = Insets.of(200f) }

        box.measure(Constraints(maxWidth = 300f, maxHeight = 200f))

        assertEquals(Vector2(0f, 0f), box.measuredSize)
    }

    private fun node(width: Dimension, height: Dimension) = Box {
        this.width = width
        this.height = height
    }

    private fun node(width: Float, height: Float) = node(Fixed(width), Fixed(height))
}
