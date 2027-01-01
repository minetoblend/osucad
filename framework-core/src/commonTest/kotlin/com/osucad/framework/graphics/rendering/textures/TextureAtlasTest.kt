// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2027 Marvin Schürz

package com.osucad.framework.graphics.rendering.textures

import com.osucad.framework.math.RectangleI
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotSame
import kotlin.test.assertSame

class TextureAtlasTest {
    @Test
    fun testFrameExcludesPadding() {
        val atlas = TextureAtlas(pageSize = 32, padding = 2)

        val texture = atlas.add(5, 3, pixels(5, 3))

        assertEquals(RectangleI(2, 2, 5, 3), texture.frame)
        assertEquals(32, texture.source.width)
        assertEquals(32, texture.source.height)
    }

    @Test
    fun testCopiesPixels() {
        val atlas = TextureAtlas(pageSize = 32)
        val first = pixels(5, 3, seed = 1)
        val second = pixels(4, 7, seed = 2)
        val third = pixels(9, 2, seed = 3)

        val textures = [
            atlas.add(5, 3, first),
            atlas.add(4, 7, second),
            atlas.add(9, 2, third),
        ]

        // read back after everything was added, so that overwritten pixels would be noticed
        assertContentEquals(first, textures[0].readPixels())
        assertContentEquals(second, textures[1].readPixels())
        assertContentEquals(third, textures[2].readPixels())
    }

    @Test
    fun testPaddingStaysTransparent() {
        val atlas = TextureAtlas(pageSize = 16, padding = 1)
        val textures = List(4) { atlas.add(6, 6, pixels(6, 6)) }
        val source = textures.first().source as TextureSource.Buffer

        for (y in 0 until 16) {
            for (x in 0 until 16) {
                val isInsideTexture = textures.any {
                    x in it.frame.left until it.frame.right && y in it.frame.top until it.frame.bottom
                }

                if (!isInsideTexture)
                    assertEquals(0, source.data.getInt((y * 16 + x) * 4), "Pixel at $x, $y isn't empty")
            }
        }
    }

    @Test
    fun testAddsPageWhenFull() {
        val atlas = TextureAtlas(pageSize = 16, padding = 1)

        val first = atlas.add(14, 14, pixels(14, 14))
        val second = atlas.add(14, 14, pixels(14, 14))

        assertNotSame(first.source, second.source)
        assertEquals(RectangleI(1, 1, 14, 14), second.frame)
    }

    @Test
    fun testFillsGapsInEarlierPages() {
        val atlas = TextureAtlas(pageSize = 16, padding = 0)

        val first = atlas.add(10, 16, pixels(10, 16))
        atlas.add(16, 16, pixels(16, 16))
        val third = atlas.add(6, 16, pixels(6, 16))

        assertSame(first.source, third.source)
    }

    @Test
    fun testRejectsTooLargeTexture() {
        val atlas = TextureAtlas(pageSize = 16, padding = 1)

        assertFailsWith<IllegalArgumentException> { atlas.add(15, 4, pixels(15, 4)) }
    }

    @Test
    fun testRejectsWrongPixelCount() {
        val atlas = TextureAtlas(pageSize = 16)

        assertFailsWith<IllegalArgumentException> { atlas.add(4, 4, ByteArray(4 * 4)) }
    }

    @Test
    fun testInvalidatesChangedArea() {
        val atlas = TextureAtlas(pageSize = 32)

        val first = atlas.add(5, 3, pixels(5, 3))
        val source = first.source as TextureSource.Buffer
        assertEquals(first.frame, source.invalidatedRect)

        val second = atlas.add(4, 7, pixels(4, 7))
        assertEquals(first.frame.growToFit(second.frame), source.invalidatedRect)
    }

    @Test
    fun testInvalidatedSinceStartsAtLastUpload() {
        val atlas = TextureAtlas(pageSize = 32)
        val source = atlas.add(5, 3, pixels(5, 3)).source as TextureSource.Buffer

        // what the renderer does after an upload
        val uploadedVersion = source.version
        source.invalidatedRect = null

        val second = atlas.add(4, 7, pixels(4, 7))
        val third = atlas.add(2, 2, pixels(2, 2))

        assertEquals(uploadedVersion, source.invalidatedSince)
        assertEquals(second.frame.growToFit(third.frame), source.invalidatedRect)
    }

    private fun pixels(width: Int, height: Int, seed: Int = 1) =
        ByteArray(width * height * 4) { (it * 7 + seed * 31).toByte() }

    private fun Texture.readPixels(): ByteArray {
        val source = source as TextureSource.Buffer

        return ByteArray(frame.width * frame.height * 4) {
            val x = frame.x + it / 4 % frame.width
            val y = frame.y + it / 4 / frame.width
            source.data.getByte((y * source.width + x) * 4 + it % 4)
        }
    }
}
