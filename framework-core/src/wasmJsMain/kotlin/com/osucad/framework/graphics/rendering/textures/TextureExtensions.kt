// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics.rendering.textures

import js.objects.unsafeJso
import web.http.blob
import web.http.fetch
import web.images.PremultiplyAlpha
import web.images.createImageBitmap
import web.images.premultiply

suspend fun Texture.Companion.fromUrl(
    url: String,
    resolution: Float = 1f,
    style: TextureStyle = TextureStyle.Default,
): Texture = Texture(
    source = TextureSource.fromUrl(url, style),
    resolution = resolution,
)

suspend fun TextureSource.Companion.fromUrl(
    url: String,
    style: TextureStyle = TextureStyle.Default,
): TextureSource {
    return fetch(url)
        .use { response ->
            check(response.ok) {
                "Failed to load texture from \"${response.url}\" with status code ${response.status}"
            }

            val imageBitmap = createImageBitmap(response.blob(), unsafeJso {
                premultiplyAlpha = PremultiplyAlpha.premultiply
            })

            TextureSource.Bitmap(
                bitmap = PlatformBitmap(imageBitmap),
                style = style,
            )
        }
}
