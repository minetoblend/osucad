@file:OptIn(ExperimentalUnsignedTypes::class)

package com.osucad.framework.platform

import com.osucad.framework.Game
import com.osucad.framework.graphics.rendering.Attribute
import com.osucad.framework.graphics.rendering.Buffer
import com.osucad.framework.graphics.rendering.Geometry
import com.osucad.framework.graphics.rendering.IndexBufferFormat
import com.osucad.framework.graphics.rendering.IndexBufferLayout
import com.osucad.framework.graphics.rendering.NativeBuffer
import com.osucad.framework.graphics.rendering.VertexBufferLayout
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

        // TODO: get the fuck rid of this as it's leaded from the playground resources folder
        val texture = Texture.fromUrl(gl, "textures/test-pattern.png")

        val shader = Shader(
            gl,
            """
            #version 300 es
            layout(location = 0) in vec2 aPos;
            layout(location = 1) in vec2 aUV;
            
            out vec2 vUV;
            
            uniform mat3 uProjection;
            
            void main() {
                gl_Position = vec4((uProjection * vec3(aPos, 1.0)).xy, 0.0, 1.0);
                vUV = aUV;
            }
        """.trimIndent(),
            """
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

        val matrix = Matrix.Identity
            .scale(2f / canvas.width, -2f / canvas.height)
            .translate(-1f, 1f)

        shader.bind()
        shader.setUniform("uProjection", matrix)
        shader.setUniform("uTexture", 0)

        val bufferSystem = GlBufferSystem(gl)
        val geometrySystem = GlGeometrySystem(gl, bufferSystem)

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

            gl.viewport(0, 0, canvas.width, canvas.height)
            gl.clearColor(0f, 0f, 0f, 1f)
            gl.clear(COLOR_BUFFER_BIT + DEPTH_BUFFER_BIT)

            shader.bind()
            geometrySystem.bind(geometry)
            texture.bind(0)
            gl.drawElements(TRIANGLES, 6, UNSIGNED_SHORT, 0)

            game.draw()
        }
    }
}