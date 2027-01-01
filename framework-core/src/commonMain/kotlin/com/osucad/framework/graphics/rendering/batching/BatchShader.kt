// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics.rendering.batching

import com.osucad.framework.graphics.rendering.shaders.GlProgram
import com.osucad.framework.graphics.rendering.shaders.GlobalUniforms
import com.osucad.framework.graphics.rendering.shaders.LocalUniforms
import com.osucad.framework.graphics.rendering.shaders.Shader

class BatchShader(
    globals: GlobalUniforms,
    val numTextures: Int,
) : Shader(
    glProgram = GlProgram(
        vertexSource = """
            #version 300 es
            layout(location = 0) in vec2 aPos;
            layout(location = 1) in vec2 aUV;
            layout(location = 2) in vec4 aColor;
            layout(location = 3) in uint aTextureIndex;
            
            out vec2 vUV;
            out vec4 vColor;
            flat out uint vTextureIndex;
            flat out uint vIsSdf;
            
            layout(std140)
            uniform GlobalUniforms {
                mat3 uProjection;
            };
            
            layout(std140)
            uniform LocalUniforms {
                mat3 uTransform;
                vec4 uColor;
            };
            
            void main() {
                gl_Position = vec4((uProjection * uTransform * vec3(aPos, 1.0)).xy, 0.0, 1.0);
                vUV = aUV;
                vColor = aColor * uColor;
                vTextureIndex = aTextureIndex & 0xFFu;
                vIsSdf = aTextureIndex >> 8;
            }
        """.trimIndent(),
        fragmentSource = buildString {
            require(numTextures in 1..16) { "numTextures $numTextures out of range 1..16" }

            appendLine(
                """
                #version 300 es
                precision highp float;
                in vec2 vUV;
                in vec4 vColor;
                flat in uint vTextureIndex;
                flat in uint vIsSdf;
                out vec4 fragColor;
            """.trimIndent()
            )

            for (i in 0 until numTextures) {
                appendLine("uniform sampler2D uTexture$i;")
            }

            appendLine("""
                float median(vec3 v) {
                    return max(min(v.r, v.g), min(max(v.r, v.g), v.b));
                }
                
                void main() {
                    vec4 color = vec4(0.0);
            """.trimIndent())
            for (i in 0 until numTextures) {
                val `if` = if (i == 0) "if" else "else if"

                appendLine(
                    """
                        $`if` (vTextureIndex == ${i}u) {
                            color = texture(uTexture$i, vUV);                        
                        }
                    """.trimIndent()
                )
            }
            appendLine(
                """
                    else {
                        color = vec4(1.0, 1.0, 0.0, 1.0);
                    }
                    
                    float dist = median(color.rgb) - 0.75;
                    float coverage = clamp(dist / max(fwidth(dist), 0.0001) + 0.5, 0.0, 1.0);

                    if (vIsSdf != 0u)
                        color = vec4(coverage);

                    fragColor = color * vColor;
                }
            """.trimIndent()
            )
        },
    ),
) {
    val globals = group(globals)

    val locals = group(LocalUniforms())

    init {
        for (i in 0 until numTextures)
            texture("uTexture$i")
    }
}
