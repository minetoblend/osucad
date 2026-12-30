// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

import com.osucad.framework.Game
import com.osucad.framework.graphics.Box
import com.osucad.framework.graphics.Container
import com.osucad.framework.graphics.Sprite
import com.osucad.framework.graphics.rendering.Renderer
import com.osucad.framework.graphics.rendering.textures.Texture
import com.osucad.framework.graphics.rendering.textures.fromUrl
import com.osucad.framework.input.plus
import com.osucad.framework.math.Color4
import com.osucad.framework.math.Color4.Companion.Orange
import com.osucad.framework.math.Vector2
import com.osucad.framework.math.degrees
import web.timers.setInterval
import kotlin.time.Duration.Companion.seconds

class PlaygroundGame : Game() {
    lateinit var sprite: Sprite
    lateinit var sprite2: Sprite

    private val renderer by inject<Renderer>()

    override suspend fun load() {
        super.load()

        println("renderer: $renderer")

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
            position = Vector2(100f)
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
                color = Orange
                blendMode = Add
                children = [
                    sprite2
                ]
            },
        ]

        setInterval(1.seconds) {
            sprite.texture = when (sprite.texture) {
                texture1 -> texture2
                else -> texture1
            }
        }

        setInterval(1.5.seconds) {
            sprite.visible = !sprite.visible
        }

        position = Vector2(200f, 200f)

        sprite.onPointerEvent += {
            if (it.type == Down) {
                it.consume()
                sprite.color = when (sprite.color) {
                    Red -> White
                    else -> Red
                }
            }
        }

        var pressed = false
        sprite2.onPointerEvent += { event ->
            when (event.type) {
                Down -> {
                    pressed = true
                    event.consume()
                }

                Up -> {
                    pressed = false
                }

                Move -> {
                    if (pressed)
                        sprite2.position += event.delta
                }
            }
        }
    }

    override fun update() {
        super.update()

        sprite.rotation += (elapsed.value.toFloat() * 0.1f).degrees
    }
}