// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

import com.osucad.framework.Game
import com.osucad.framework.graphics.Box
import com.osucad.framework.graphics.Container
import com.osucad.framework.graphics.Insets
import com.osucad.framework.graphics.Row
import com.osucad.framework.graphics.layout.LayoutSize
import com.osucad.framework.graphics.Sprite
import com.osucad.framework.graphics.layout.Dimension
import com.osucad.framework.graphics.rendering.Renderer
import com.osucad.framework.graphics.rendering.textures.Texture
import com.osucad.framework.graphics.rendering.textures.fromUrl
import com.osucad.framework.graphics.useHovered
import com.osucad.framework.input.*
import com.osucad.framework.math.Color4
import com.osucad.framework.math.Color4.Companion.Orange
import com.osucad.framework.math.Vector2
import com.osucad.framework.math.degrees
import com.osucad.framework.math.lerp
import com.osucad.framework.reactivity.effect
import com.osucad.framework.timing.ms
import kotlin.math.exp
import kotlin.random.Random
import kotlin.time.Duration.Companion.seconds

class PlaygroundGame : Game() {
    lateinit var sprite: Sprite
    lateinit var sprite2: Sprite
    lateinit var hoverBox: Box
    lateinit var hoverBox2: Box
    lateinit var hoverBoxRow: Row
    var hoverBox2TargetScale = Vector2.One
    var hoverBox2TargetWidth = 200f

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

        hoverBox = Box {
            size = LayoutSize.Fixed(200f)
            origin = Center
            margin = Insets.of(10f)
        }
        hoverBox2 = Box {
            size = LayoutSize.Fixed(200f)
            origin = Center
            margin = Insets.of(10f)
        }

        hoverBoxRow = Row {
            spacing = 50f

            children = [
                hoverBox,
                hoverBox2,
            ]
        }

        children = [
            Box {
                size = LayoutSize.Fixed(1000f, 1000f)
                color = Color4.DarkSlateGray
                shear = Vector2(0.5f, 0f)
            },
            sprite,
            Container {
                makeRenderGroup()
                color = Orange
                blendMode = Add
                children = [
                    sprite2,
                ]
            },
            hoverBoxRow
        ]

        scheduler.addDelayed(1.seconds, repeat = true) {
            sprite.texture = when (sprite.texture) {
                texture1 -> texture2
                else -> texture1
            }
        }

        scheduler.addDelayed(1.5.seconds, repeat = true) {
            sprite.visible = !sprite.visible
        }

        sprite.onClick += { event ->
            event.consume()
            sprite.color = when (sprite.color) {
                Red -> White
                else -> Red
            }
        }

        sprite2.pointerInput {
            detectDragGestures {
                sprite2.position += it.delta
            }
        }

        sprite2.pointerInput {
            while (true) {
                awaitLongPress(500.ms, button = Left)
                sprite2.scale = Vector2(1.1f)
                awaitPointerUp(button = Left)
                sprite2.scale = Vector2(1f)
            }
        }

        val hovered by hoverBox.useHovered()
        effect {
            hoverBox2TargetWidth = if (hovered) 220f else 200f
        }

        val hovered2 by hoverBox2.useHovered()
        effect {
            hoverBox2TargetScale = if (hovered2) Vector2(1.1f) else Vector2(1f)
        }

        hoverBox.onClick += {
            hoverBoxRow.spacing = 10f + Random.nextFloat() * 100f
        }
    }

    override fun update() {
        super.update()

        sprite.rotation += (elapsed.value.toFloat() * 0.1f).degrees

        hoverBox.width = Dimension.Fixed(
            lerp(
                hoverBox2TargetWidth,
                hoverBox.drawWidth,
                exp(-0.03 * elapsed.value).toFloat(),
            ),
        )
        hoverBox2.scale = lerp(
            hoverBox2TargetScale,
            hoverBox2.scale,
            exp(-0.03 * elapsed.value).toFloat(),
        )
    }
}

private fun lerp(a: Float, b: Float, t: Float) = a + (b - a) * t
