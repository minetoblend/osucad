// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2027 Marvin Schürz

package com.osucad.framework.graphics.effects

import com.osucad.framework.graphics.rendering.pipes.EffectPipe
import com.osucad.framework.graphics.rendering.pipes.RenderPipeKey

// TODO: the pipe that knows how to apply it, same as Drawable.renderPipe
// TODO: add a list of effects to Drawable, changing it changes the structure of the render group

/** Changes how a drawable and everything inside of it is drawn. */
interface Effect {
    val pipe: RenderPipeKey<EffectPipe<*>>
}

// TODO: push is called before the drawable is added, pop after all of its children. Neither of them has to end the batch
// TODO: update is called when the drawable changed without a change in structure, for example when it moved
// TODO: call them in Renderer.render, walkAllChildren needs a way to tell when it's done with a drawable's children

// TODO: the shape to clip to

/** Only shows what's inside of a shape. */
class Clip : Effect {
    override val pipe: RenderPipeKey<EffectPipe<*>>
        get() = TODO("Not yet implemented")
}
