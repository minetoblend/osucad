// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics

import com.osucad.framework.graphics.rendering.RenderGroup
import com.osucad.framework.math.Color4
import com.osucad.framework.math.Matrix
import com.osucad.framework.utils.fastForEach
import com.osucad.framework.utils.throwIfDisposed
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

open class Container : Drawable() {
    internal var ownRenderGroup: RenderGroup? = null
        private set

    val isRenderGroup: Boolean get() = ownRenderGroup != null

    fun makeRenderGroup(): RenderGroup {
        ownRenderGroup?.let { return it }

        renderGroup?.onStructureChanged()

        val group = RenderGroup(this)

        ownRenderGroup = group
        children.fastForEach { it.renderGroup = group }

        return group
    }

    override var renderGroup: RenderGroup?
        get() = super.renderGroup
        set(value) {
            super.renderGroup = value

            if (isRenderGroup)
                return

            for (child in children)
                child.renderGroup = value
        }

    override val groupTransform: Matrix
        get() = if (isRenderGroup) Matrix.Identity else super.groupTransform

    override val groupColor: Color4
        get() = if (isRenderGroup) Color4.White else super.groupColor

    private val _children = mutableListOf<Drawable>()

    var children: List<Drawable>
        get() = _children
        set(value) {
            clear()
            addAll(value)
        }

    override suspend fun loadAsyncComplete() {
        super.loadAsyncComplete()

        coroutineScope {
            _children.fastForEach {
                launch(start = UNDISPATCHED) { it.loadAsync(clock) }
            }
        }
    }

    suspend fun <T : Drawable> loadComponentAsync(child: T): T {
        child.loadAsync(clock)
        return child
    }

    override fun updateSubTree(): Boolean {
        if (!super.updateSubTree()) return false

        _children.fastForEach { it.updateSubTree() }

        return true
    }

    private val childRenderGroup get() = ownRenderGroup ?: renderGroup

    fun <T : Drawable> add(child: T): T = add(children.size, child)

    fun <T : Drawable> add(index: Int, child: T): T {
        child.throwIfDisposed()
        check(child.parent == null) { "Cannot add a drawable which is already parented to another container" }
        check(child.loadState != Loading) {
            "Cannot add a child that is currently loading. " +
                    "(encountering this usually means the drawable is performing a suspending load)"
        }

        _children.add(index, child)

        child.parent = this
        child.renderGroup = childRenderGroup

        if (loadState >= Loading)
            child.load(clock)

        childRenderGroup?.onStructureChanged()

        return child
    }

    fun addAll(children: Iterable<Drawable>) {
        for (child in children)
            add(child)
    }

    fun remove(child: Drawable, disposeImmediately: Boolean = true): Boolean {
        if (!_children.remove(child))
            return false

        child.parent = null
        child.renderGroup = null

        if (disposeImmediately)
            child.dispose()

        childRenderGroup?.onStructureChanged()

        return true
    }

    fun clear(disposeImmediately: Boolean = true) {
        while (_children.isNotEmpty())
            remove(_children.first(), disposeImmediately)
    }

    override fun doDispose() {
        super.doDispose()

        children.fastForEach { it.dispose() }
        ownRenderGroup?.dispose()
    }

    override fun onTransformsChanged() {
        super.onTransformsChanged()

        if (ownRenderGroup != null)
            return

        _children.fastForEach {
            it.onTransformsChanged()
        }
    }

    companion object {
        inline operator fun invoke(init: (@DrawableDsl Container).() -> Unit): Container = Container().apply(init)
    }
}
