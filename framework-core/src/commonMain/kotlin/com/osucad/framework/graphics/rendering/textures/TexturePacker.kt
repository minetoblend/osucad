// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2027 Marvin Schürz

package com.osucad.framework.graphics.rendering.textures

import com.osucad.framework.math.RectangleI
import com.osucad.framework.math.Vector2I

interface TexturePacker {
    fun claimSlot(width: Int, height: Int): Vector2I?
}

class GuillotinePacker(
    pageSize: Int = 1024,
    private val minSlotSize: Int = 1,
) : TexturePacker {
    private val freeSlots = mutableListOf(RectangleI(0, 0, pageSize, pageSize))

    override fun claimSlot(width: Int, height: Int): Vector2I? {
        val [index, rect] = freeSlots
            .withIndex()
            .filter { [_, rect] -> rect.canFit(width, height) }
            .ifEmpty { return null }
            .minBy { [_, rect] ->
                minOf(rect.width - width, rect.height - height)
            }

        freeSlots.removeAt(index)

        val widthRemaining = rect.width - width
        val heightRemaining = rect.height - height

        if (widthRemaining < heightRemaining) { // cut horizontally
            // right
            addFreeSlot(
                RectangleI(
                    rect.x + width,
                    rect.y,
                    widthRemaining,
                    height,
                ),
            )

            // bottom
            addFreeSlot(
                RectangleI(
                    rect.x,
                    rect.y + height,
                    rect.width,
                    heightRemaining,
                ),
            )
        } else { // cut vertically
            // right
            addFreeSlot(
                RectangleI(
                    rect.x + width,
                    rect.y,
                    widthRemaining,
                    rect.height,
                ),
            )

            // bottom
            addFreeSlot(
                RectangleI(
                    rect.x,
                    rect.y + height,
                    width,
                    heightRemaining,
                ),
            )
        }

        return rect.position
    }

    private fun addFreeSlot(rect: RectangleI) {
        if (rect.width >= minSlotSize && rect.height >= minSlotSize)
            freeSlots += rect
    }

    private fun RectangleI.canFit(width: Int, height: Int): Boolean = width <= this.width && height <= this.height
}
