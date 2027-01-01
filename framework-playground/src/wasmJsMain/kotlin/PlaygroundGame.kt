// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

import com.osucad.framework.Game
import com.osucad.framework.graphics.*
import com.osucad.framework.graphics.layout.LayoutSize
import com.osucad.framework.graphics.layout.px
import com.osucad.framework.graphics.text.FontManager
import com.osucad.framework.graphics.text.FontSpec
import com.osucad.framework.graphics.text.FontWeight
import com.osucad.framework.graphics.text.SpanStyle
import com.osucad.framework.graphics.text.SpriteText
import com.osucad.framework.graphics.text.annotatedString
import com.osucad.framework.math.Color4
import com.osucad.framework.math.Vector2
import js.typedarrays.Int8Array
import web.http.arrayBuffer
import web.http.fetch

@OptIn(ExperimentalWasmJsInterop::class)
private suspend fun fetchFont(url: String): ByteArray {
    val data = fetch(url).use { Int8Array(it.arrayBuffer()) }
    return ByteArray(data.length) { data[it].toInt().toByte() }
}

object NunitoSans {
    private const val FAMILY = "Nunito Sans"
    val Regular: FontSpec = FontSpec(FAMILY, FontWeight.Regular)
    val Bold: FontSpec = FontSpec(FAMILY, FontWeight.Bold)

    suspend fun load() {
        val bytes = fetchFont("fonts/NunitoSans-Variable.ttf")
        for (spec in [Regular, Bold])
            FontManager.loadFont(spec, bytes, preloadAscii = spec == Regular)
    }
}

object NotoSansJP {
    private const val FAMILY = "Noto Sans JP"
    val Regular: FontSpec = FontSpec(FAMILY, FontWeight.Regular)

    suspend fun load() {
        val bytes = fetchFont("fonts/NotoSansJP-Regular.woff")
        FontManager.loadFont(Regular, bytes)
    }
}

class PlaygroundGame : Game() {


    override suspend fun load() {
        super.load()

        NunitoSans.load()
        NotoSansJP.load()

        FontManager.addFallback(NotoSansJP.Regular)

        child = Column {
            size = Fill

            children = [
                Box {
                    width = Fill
                    height = 80.px
                    color = Color4.fromHex("222228")
                },
                Row {
                    size = Fill
                    children = [
                        Box {
                            width = 60.px
                            height = Fill
                            margin = Insets.of(10f)
                        },
                        Column {
                            width = Fill
                            height = 80.px

                            children = [12f, 14f, 16f, 24f, 256f].map { size ->
                                SpriteText {
                                    text = annotatedString {
                                        withStyle(font = NunitoSans.Bold, color = Red) {
                                            append("Hello")
                                        }
                                        append(", 世界 $size")
                                    }
                                    font = NunitoSans.Regular
                                    fontSize = size
                                }
                            }
                        },
//                        PlayfieldAdjustmentContainer(
//                            Container {
//                                width = 512.px
//                                height = 384.px
//
//                                children = [
//                                    SpriteText().apply {
//                                        text = "Hello, 世界"
//                                        font = nunitoSans
//
//                                        scheduler.addDelayed(1.seconds, true) {
//                                            text += (('a'..'z')).random()
//                                        }
//                                    },
//                                ]
//                            },
//                        ),
                        Box {
                            width = 60.px
                            height = Fill
                            margin = Insets.of(10f)
                        },
                    ]
                },
                Box {
                    width = Fill
                    height = 120.px
                    color = Color4.fromHex("222228")
                },
            ]
        }
    }
}

class PlayfieldAdjustmentContainer(
    val playfield: Drawable
) : Container() {
    private val scalingContainer = Container {
        child = playfield
        origin = Center
    }

    init {
        child = scalingContainer
        size = Fill
    }

    override fun update() {
        super.update()

        scalingContainer.size = LayoutSize.Fixed(playfield.drawSize)
        scalingContainer.position = drawSize / 2f
        scalingContainer.scale = Vector2(
            (drawSize / playfield.drawSize).componentWiseMin(),
        )
    }
}
