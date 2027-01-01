// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2027 Marvin Schürz

package com.osucad.framework.graphics.rendering.textures

import com.osucad.framework.math.RectangleI
import com.osucad.framework.math.Vector2I
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GuillotinePackerTest {
    private val packer = GuillotinePacker(pageSize = 100)

    @Test
    fun testFirstSlotIsTopLeft() {
        assertEquals(Vector2I(0, 0), packer.claimSlot(30, 20))
    }

    @Test
    fun testSlotAsLargeAsPage() {
        assertEquals(Vector2I(0, 0), packer.claimSlot(100, 100))
        assertNull(packer.claimSlot(1, 1))
    }

    @Test
    fun testTooLargeForPage() {
        assertNull(packer.claimSlot(101, 10))
        assertNull(packer.claimSlot(10, 101))
    }

    @Test
    fun testRejectedSlotTakesNoSpace() {
        assertNull(packer.claimSlot(101, 10))
        assertNotNull(packer.claimSlot(100, 100))
    }

    @Test
    fun testSmallSlotFitsAfterLargeOneWasRejected() {
        packer.claimSlot(60, 60)

        assertNull(packer.claimSlot(60, 60))
        assertNotNull(packer.claimSlot(40, 40))
    }

    @Test
    fun testFillsPageCompletely() {
        val slots = List(4) { assertNotNull(packer.claimRect(50, 50)) }

        assertAllInside(slots, pageSize = 100)
        assertNoOverlaps(slots)
        assertNull(packer.claimSlot(1, 1))
    }

    @Test
    fun testPrefersTightestFit() {
        // leaves a wide gap on the right and a 10px high one at the bottom
        packer.claimSlot(60, 90)

        assertEquals(Vector2I(0, 90), packer.claimSlot(30, 10))
    }

    @Test
    fun testKeepsLargeSpaceBelowInOnePiece() {
        packer.claimSlot(90, 10)

        assertEquals(Vector2I(0, 10), packer.claimSlot(100, 90))
    }

    @Test
    fun testKeepsLargeSpaceToTheRightInOnePiece() {
        packer.claimSlot(10, 90)

        assertEquals(Vector2I(10, 0), packer.claimSlot(90, 100))
    }

    @Test
    fun testDropsLeftoversBelowMinSlotSize() {
        val packer = GuillotinePacker(pageSize = 100, minSlotSize = 8)

        // leaves 5px on the right and 10px at the bottom
        packer.claimSlot(95, 90)

        assertNull(packer.claimSlot(5, 50))
        assertEquals(Vector2I(0, 90), packer.claimSlot(50, 10))
    }

    @Test
    fun testRandomSizesNeverOverlap() {
        val random = Random(1)
        val packer = GuillotinePacker(pageSize = 512)

        val slots = List(500) {
            packer.claimRect(random.nextInt(5, 60), random.nextInt(5, 60))
        }.filterNotNull()

        assertTrue(slots.size > 100, "Only ${slots.size} slots fit")
        assertAllInside(slots, pageSize = 512)
        assertNoOverlaps(slots)
    }

    private fun TexturePacker.claimRect(width: Int, height: Int): RectangleI? =
        claimSlot(width, height)?.let { RectangleI(it, Vector2I(width, height)) }

    private fun assertAllInside(slots: List<RectangleI>, pageSize: Int) {
        for (slot in slots) {
            val inside = slot.left >= 0 && slot.top >= 0 && slot.right <= pageSize && slot.bottom <= pageSize
            assertTrue(inside, "$slot is outside of the page")
        }
    }

    private fun assertNoOverlaps(slots: List<RectangleI>) {
        for (i in slots.indices) {
            for (j in 0 until i) {
                val a = slots[i]
                val b = slots[j]
                val overlaps = a.left < b.right && b.left < a.right && a.top < b.bottom && b.top < a.bottom

                assertTrue(!overlaps, "$a overlaps $b")
            }
        }
    }
}
