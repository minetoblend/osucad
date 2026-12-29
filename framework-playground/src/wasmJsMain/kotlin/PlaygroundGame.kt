// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

import com.osucad.framework.Game
import com.osucad.framework.graphics.Box
import com.osucad.framework.graphics.Container
import com.osucad.framework.graphics.Sprite
import com.osucad.framework.graphics.rendering.textures.Texture
import com.osucad.framework.graphics.rendering.textures.fromUrl
import com.osucad.framework.math.Color4
import com.osucad.framework.math.Color4.Companion.Orange
import com.osucad.framework.math.Vector2
import com.osucad.framework.math.degrees
import web.timers.setInterval
import kotlin.time.Duration.Companion.seconds

class PlaygroundGame : Game() {
    lateinit var sprite: Sprite
    lateinit var sprite2: Sprite

    override suspend fun load() {
        super.load()

        val texture1 = Texture.fromUrl("textures/test-pattern.png")
        val texture2 = Texture.fromUrl("textures/circle.png")

        sprite = Sprite {
            x = 300f
            y = 300f

            texture = texture1

            scale = Vector2(2f, 1f)
            origin = Center
            color = Orange
        }

        sprite2 = Sprite {
            texture = texture2
        }

        children = [
            Box {
                size = Vector2(1000f, 1000f)
                color = Color4.DarkSlateGray
                shear = Vector2(0.5f, 0f)
            },
            sprite,
            Container {
                makeRenderGroup()
                color = Color4.Red
                alpha = 0.5f
                children = [
                    sprite2,
                ]
            },
        ]

        setInterval(1.seconds) {
            sprite.texture = when (sprite.texture) {
                texture1 -> texture2
                else -> texture1
            }
        }

        position = Vector2(200f, 200f)
    }

    override fun update() {
        super.update()

        sprite.rotation += (elapsed.value.toFloat() * 0.1f).degrees
    }
}