@file:OptIn(ExperimentalUnsignedTypes::class)

package com.osucad.framework.platform

import com.osucad.framework.Game
import com.osucad.framework.graphics.rendering.*
import com.osucad.framework.graphics.rendering.shaders.GlProgram
import com.osucad.framework.graphics.rendering.shaders.GlobalUniforms
import com.osucad.framework.graphics.rendering.shaders.Shader
import com.osucad.framework.graphics.rendering.textures.Texture
import com.osucad.framework.graphics.rendering.textures.TextureStyle
import com.osucad.framework.graphics.rendering.textures.fromUrl
import com.osucad.framework.graphics.webgl.*
import com.osucad.framework.math.Matrix
import js.numbers.plus
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import web.animations.awaitAnimationFrame
import web.device.devicePixelRatio
import web.dom.ElementId
import web.dom.document
import web.gl.*
import web.html.HTMLCanvasElement
import web.window.window
import kotlin.collections.contains


class WebHost(
    private val game: Game,
    private val canvasId: String,
) {
    suspend fun run() = withContext(Dispatchers.Unconfined) {
        val canvas = document.getElementById(ElementId(canvasId)) as HTMLCanvasElement

        val gl = canvas.getContext(WebGL2RenderingContext.ID)
            ?: error("WebGL2 is not supported")

        canvas.width = (window.innerWidth * devicePixelRatio).toInt()
        canvas.height = (window.innerHeight * devicePixelRatio).toInt()

        val renderer = GlRenderer(gl)

        // TODO: get the fuck rid of this as it's loaded from the playground resources folder
        val texture = Texture.fromUrl("textures/test-pattern.png")

        val shader = DummyShader()

        shader.globalUniforms.projection = Matrix.Identity
            .scale(2f / canvas.width, -2f / canvas.height)
            .translate(-1f, 1f)

        shader.texture = texture.source


        val geometry = Geometry(
            persistentListOf(
                VertexBufferLayout(
                    buffer = Buffer(
                        data = NativeBuffer(
                            byteSize = 16 * Float.SIZE_BYTES
                        ).apply {
                            floatArrayOf(
                                100f, 100f, 0f, 0f,
                                356f, 100f, 1f, 0f,
                                100f, 356f, 0f, 1f,
                                356f, 356f, 1f, 1f,
                            ).forEachIndexed { index, value ->
                                setFloat(index * Float.SIZE_BYTES, value)
                            }
                        },
                        usage = Vertex,
                        isStatic = true,
                    ),
                    Attribute(0, Float32x2),
                    Attribute(1, Float32x2)
                ),
            ),
            indexBuffer = IndexBufferLayout(
                buffer = Buffer(
                    NativeBuffer(6 * UShort.SIZE_BYTES).apply {
                        ushortArrayOf(
                            0u, 1u, 2u,
                            1u, 3u, 2u,
                        ).forEachIndexed { index, value ->
                            setUShort(index * UShort.SIZE_BYTES, value)
                        }
                    },
                    Index,
                    isStatic = true,
                ),
                format = Uint16
            )
        )

        gl.enable(BLEND)
        gl.blendFunc(ONE, ONE_MINUS_SRC_ALPHA)

        while (true) {
            awaitAnimationFrame()
            game.update()

            renderer.beginFrame(canvas.width, canvas.height)

            renderer.shaders.bind(shader)
            renderer.geometry.bind(geometry)
            renderer.textures.bind(texture.source)
            gl.drawElements(TRIANGLES, 6, UNSIGNED_SHORT, 0)

            game.draw()

            renderer.endFrame()
        }
    }
}

private class DummyShader : Shader(
    GlProgram(
        vertexSource = """
            #version 300 es
            layout(location = 0) in vec2 aPos;
            layout(location = 1) in vec2 aUV;
            
            out vec2 vUV;
            
            layout(std140)
            uniform GlobalUniforms {
                mat3 uProjection;
            };
            
            void main() {
                gl_Position = vec4((uProjection * vec3(aPos, 1.0)).xy, 0.0, 1.0);
                vUV = aUV;
            }
        """.trimIndent(),
        fragmentSource = """
            #version 300 es
            precision highp float;
            in vec2 vUV;
            out vec4 fragColor;
            
            uniform sampler2D uTexture;
            
            void main() {
                fragColor = texture(uTexture, vUV);
            }
        """.trimIndent()
    )
) {
    var globalUniforms = group(GlobalUniforms())
    var texture by texture("uTexture")
}