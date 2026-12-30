// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics.rendering


enum class VertexFormat(
    val componentType: ComponentType,
    val componentSize: Int,
    val componentCount: Int,
) {
    Float32(ComponentType.Float, Float.SIZE_BYTES, 1),
    Float32x2(ComponentType.Float, Float.SIZE_BYTES, 2),
    Float32x3(ComponentType.Float, Float.SIZE_BYTES, 3),
    Float32x4(ComponentType.Float, Float.SIZE_BYTES, 4),
    Unorm8x2(Unorm, UByte.SIZE_BYTES, 2),
    Unorm8x4(Unorm, UByte.SIZE_BYTES, 4),
    Uint32(Uint, UInt.SIZE_BYTES, 1);

    val sizeBytes = componentSize * componentCount

    val normalized get() = componentType.normalized

    val isInteger get() = componentType.isInteger
}
