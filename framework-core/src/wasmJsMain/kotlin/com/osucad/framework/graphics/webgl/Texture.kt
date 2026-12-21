package com.osucad.framework.graphics.webgl

import js.objects.unsafeJso
import web.gl.*
import web.http.blob
import web.http.fetch
import web.images.ImageBitmap
import web.images.PremultiplyAlpha
import web.images.createImageBitmap
import web.images.premultiply

private const val GL_TEXTURE0 = 0x84C0

private fun textureUnit(unit: Int): GLenum = (GL_TEXTURE0 + unit).toJsNumber().unsafeCast()

class Texture private constructor(
    private val gl: WebGL2RenderingContext,
    private val texture: WebGLTexture,
    val width: Int,
    val height: Int,
) {
    fun bind(unit: Int) {
        gl.activeTexture(textureUnit(unit))
        gl.bindTexture(TEXTURE_2D, texture)
    }

    companion object {
        operator fun invoke(gl: WebGL2RenderingContext, image: ImageBitmap): Texture {
            val texture = gl.createTexture()

            gl.bindTexture(TEXTURE_2D, texture)
            gl.texParameteri(TEXTURE_2D, TEXTURE_MIN_FILTER, LINEAR)
            gl.texParameteri(TEXTURE_2D, TEXTURE_MAG_FILTER, LINEAR)
            gl.texParameteri(TEXTURE_2D, TEXTURE_WRAP_S, CLAMP_TO_EDGE)
            gl.texParameteri(TEXTURE_2D, TEXTURE_WRAP_T, CLAMP_TO_EDGE)


            gl.texImage2D(TEXTURE_2D, 0, RGBA8, RGBA, UNSIGNED_BYTE, image)
            gl.bindTexture(TEXTURE_2D, null)

            return Texture(gl, texture, image.width, image.height)
        }

        suspend fun fromUrl(gl: WebGL2RenderingContext, url: String): Texture {
            return fetch(url)
                .use { response ->
                    check(response.ok) {
                        "Failed to load texture from \"${response.url}\" with status code ${response.status}"
                    }

                    val imageBitmap = createImageBitmap(response.blob(), unsafeJso {
                        premultiplyAlpha = PremultiplyAlpha.premultiply
                    })

                    Texture(gl, imageBitmap)
                }
        }
    }
}