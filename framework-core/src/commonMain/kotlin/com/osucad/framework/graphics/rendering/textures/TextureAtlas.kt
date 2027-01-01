// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2027 Marvin Schürz

package com.osucad.framework.graphics.rendering.textures

import com.osucad.framework.graphics.rendering.NativeBuffer
import com.osucad.framework.math.RectangleI
import com.osucad.framework.math.Vector2I

class TextureAtlas(
    val pageSize: Int = 1024,
    val padding: Int = 1,
    val style: TextureStyle = TextureStyle.Default,
    private val texturePacker: (Int) -> TexturePacker = ::GuillotinePacker,
) {
    private val pages = mutableListOf<Page>()

    fun add(pixels: PixelBuffer): Texture =
        add(pixels.width, pixels.height, pixels.buffer)

    fun add(width: Int, height: Int, pixels: ByteArray): Texture {
        require(pixels.size == width * height * 4) { "Incorrectly sized pixels array (${pixels.size} vs $width * $height * 4)" }

        val [page, slot] = findSlot(width + padding * 2, height + padding * 2)

        val position = slot + Vector2I(padding)

        val frame = RectangleI(position.x, position.y, width, height)

        val buffer = page.source.data
        for (y in 0 until height) {
            for (x in 0 until width) {
                val srcOffset = (y * width + x) * 4
                val dstOffset = ((position.y + y) * pageSize + position.x + x) * 4

                buffer.setByte(dstOffset + 0, pixels[srcOffset + 0])
                buffer.setByte(dstOffset + 1, pixels[srcOffset + 1])
                buffer.setByte(dstOffset + 2, pixels[srcOffset + 2])
                buffer.setByte(dstOffset + 3, pixels[srcOffset + 3])
            }
        }

        page.source.invalidate(frame)

        return Texture(
            source = page.source,
            frame = frame,
        )
    }

    private fun findSlot(width: Int, height: Int): Pair<Page, Vector2I> {
        require(width <= pageSize && height <= pageSize) {
            "Cannot allocate slot larger than $pageSize ($width x $height was requested)"
        }

        for (page in pages) {
            val slot = page.packer.claimSlot(width, height)
            if (slot != null)
                return page to slot
        }

        val buffer = NativeBuffer(pageSize * pageSize * 4)
        val newPage = Page(
            packer = texturePacker(pageSize),
            source = TextureSource.Buffer(pageSize, pageSize, buffer, style),
        )

        pages += newPage

        val slot = newPage.packer.claimSlot(width, height)!!

        return newPage to slot
    }

    private class Page(
        val packer: TexturePacker,
        val source: TextureSource.Buffer,
    )
}
