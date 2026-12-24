// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics.rendering.pipes

import com.osucad.framework.graphics.Drawable

interface RenderPipe<in T : Drawable> {
    fun draw(drawable: T)
}
