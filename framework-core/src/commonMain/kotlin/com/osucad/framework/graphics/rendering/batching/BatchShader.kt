// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics.rendering.batching

import com.osucad.framework.graphics.rendering.shaders.GlProgram
import com.osucad.framework.graphics.rendering.shaders.GlobalUniforms
import com.osucad.framework.graphics.rendering.shaders.LocalUniforms
import com.osucad.framework.graphics.rendering.shaders.Shader

class BatchShader(
    globals: GlobalUniforms,
    masking: MaskingUniforms,
    val numTextures: Int,
) : Shader(
    glProgram = GlProgram(
        vertexSource = """
            #version 300 es
            layout(location = 0) in vec2 aPos;
            layout(location = 1) in vec2 aUV;
            layout(location = 2) in vec4 aColor;
            layout(location = 3) in uint aTextureIndex;
            
            out vec2 vPosition;
            out vec2 vUV;
            out vec4 vColor;
            flat out uint vTextureIndex;
            flat out uint vIsSdf;
            flat out uint vIsBorder;
            flat out uint vMaskIndex;
            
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
                vPosition = aPos;
                vUV = aUV;
                vColor = aColor * uColor;
                vTextureIndex = aTextureIndex & 0xFFu;
                vIsSdf = (aTextureIndex >> 8) & 1u;
                vIsBorder = (aTextureIndex >> 9) & 1u;
                vMaskIndex = aTextureIndex >> 10;
            }
        """.trimIndent(),
        fragmentSource = buildString {
            require(numTextures in 1..16) { "numTextures $numTextures out of range 1..16" }

            appendLine(
                """
                #version 300 es
                precision highp float;
                in vec2 vPosition;
                in vec2 vUV;
                in vec4 vColor;
                flat in uint vTextureIndex;
                flat in uint vIsSdf;
                flat in uint vIsBorder;
                flat in uint vMaskIndex;
                out vec4 fragColor;
                
                layout(std140)
                uniform MaskingUniforms {
                    vec4 uMasks[1024];
                };
            """.trimIndent()
            )

            for (i in 0 until numTextures) {
                appendLine("uniform sampler2D uTexture$i;")
            }

            appendLine("""
                float median(vec3 v) {
                    return max(min(v.r, v.g), min(max(v.r, v.g), v.b));
                }
                
                float roundedBox(vec2 p, vec2 halfSize, float radius) {
                    vec2 q = abs(p) - halfSize + radius;
                    return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - radius;
                }
                
                float edgeCoverage(float dist) {
                    return clamp(0.5 - dist / max(fwidth(dist), 0.0001), 0.0, 1.0);
                }
                
                float maskDistance(uint maskIndex) {
                    vec4 abcd = uMasks[maskIndex * 4u];
                    vec4 txTyWidthHeight = uMasks[maskIndex * 4u + 1u];
                    vec4 radiusBorderWidth = uMasks[maskIndex * 4u + 2u];
                    
                    mat2 rotationScale = mat2(abcd.xy, abcd.zw);
                    vec2 local = rotationScale * vPosition + txTyWidthHeight.xy;
                    
                    vec2 halfSize = txTyWidthHeight.zw;
                    float radius = radiusBorderWidth.x;

                    return roundedBox(local - halfSize, halfSize, radius);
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
                    
                    float sdfCoverage = edgeCoverage(0.75 - median(color.rgb));

                    if (vIsSdf != 0u)
                        color = vec4(sdfCoverage);
                        
                    fragColor = color * vColor;

                    float maskDist = maskDistance(vMaskIndex);
                    float maskCoverage = edgeCoverage(maskDist);
                    
                    float borderWidth = uMasks[vMaskIndex * 4u + 2u].y;
                    float innerCoverage = edgeCoverage(maskDist + borderWidth);
                    
                    if (vIsBorder != 0u)
                        fragColor *= maskCoverage - innerCoverage;
                    else if (vMaskIndex != 0u)
                        fragColor *= maskCoverage;
                }
            """.trimIndent()
            )
        },
    ),
) {
    val globals = group(globals)
    val masking = group(masking)

    val locals = group(LocalUniforms())

    init {

        for (i in 0 until numTextures)
            texture("uTexture$i")
    }
}
