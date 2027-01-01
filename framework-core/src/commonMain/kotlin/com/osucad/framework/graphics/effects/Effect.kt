// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2027 Marvin Schürz

package com.osucad.framework.graphics.effects

import com.osucad.framework.graphics.rendering.pipes.EffectPipe
import com.osucad.framework.graphics.rendering.pipes.RenderPipeKey

/** Changes how a drawable and everything inside of it is drawn. */
interface Effect {
    val pipe: RenderPipeKey<EffectPipe<*>>
}


