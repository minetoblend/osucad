// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics

import com.osucad.framework.di.DependencyContainer
import com.osucad.framework.di.MutableDependencyContainer
import com.osucad.framework.graphics.effects.Effect
import com.osucad.framework.graphics.layout.Constraints
import com.osucad.framework.graphics.rendering.RenderGroup
import com.osucad.framework.math.Color4
import com.osucad.framework.math.Matrix
import com.osucad.framework.math.Vector2
import com.osucad.framework.utils.className
import com.osucad.framework.utils.fastForEach
import com.osucad.framework.utils.throwIfDisposed
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.max

open class Container : Drawable() {
    internal var ownRenderGroup: RenderGroup? = null
        private set

    val isRenderGroup: Boolean get() = ownRenderGroup != null

    fun makeRenderGroup(): RenderGroup {
        ownRenderGroup?.let { return it }

        renderGroup?.onStructureChanged()

        val group = RenderGroup(this)

        ownRenderGroup = group
        children.fastForEach {
            it.renderGroup = group
            it.invalidate(Parent)
        }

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

    override val groupColorAlpha: Color4
        get() = if (isRenderGroup) Color4.White else super.groupColorAlpha

    private val _children = mutableListOf<Drawable>()

    var children: List<Drawable>
        get() = _children
        set(value) {
            clear()
            addAll(value)
        }

    var child: Drawable
        get() {
            check(_children.size == 1) { "Cannot access ${className}.child unless there is exactly one child" }
            return _children[0]
        }
        set(value) {
            children = [value]
        }

    override var effects: List<Effect>
        get() = super.effects
        set(value) {
            super.effects = value
            ownRenderGroup?.onStructureChanged()
        }

    override suspend fun loadAsyncComplete() {
        super.loadAsyncComplete()

        coroutineScope {
            _children.fastForEach {
                launch(start = UNDISPATCHED) { it.loadAsync(clock, dependenciesForChildren) }
            }
        }
    }

    suspend fun <T : Drawable> loadComponentAsync(child: T): T {
        child.loadAsync(clock, dependenciesForChildren)
        return child
    }

    private var _childDependencies: MutableDependencyContainer? = null

    protected val childDependencies: MutableDependencyContainer
        get() = _childDependencies
            ?: MutableDependencyContainer(dependencies ?: error("Drawable has not been loaded yet"))
                .also { _childDependencies = it }

    private val dependenciesForChildren: DependencyContainer
        get() = _childDependencies ?: dependencies!!

    override fun updateSubTree(): Boolean {
        if (!super.updateSubTree()) return false

        _children.fastForEach { it.updateSubTree() }

        return true
    }

    protected inline fun <reified T : Any> provide(value: T) {
        childDependencies.provide(value)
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

        child._parent = this
        child.renderGroup = childRenderGroup
        if (child.requestsPositionalInputSubtree)
            requestsPositionalInputSubtree = true

        if (loadState >= Loading)
            child.load(clock, dependenciesForChildren)

        requestLayout()
        childRenderGroup?.onStructureChanged()

        return child
    }

    override fun buildPositionalInputQueue(screenSpacePosition: Vector2, queue: MutableList<Drawable>): Boolean {
        if (!requestsPositionalInputSubtree || !visible)
            return false

        super.buildPositionalInputQueue(screenSpacePosition, queue)
        children.fastForEach { it.buildPositionalInputQueue(screenSpacePosition, queue) }
        return true
    }

    fun addAll(children: Iterable<Drawable>) {
        for (child in children)
            add(child)
    }

    fun remove(child: Drawable, disposeImmediately: Boolean = true): Boolean {
        if (!_children.remove(child))
            return false

        child._parent = null
        child.renderGroup = null

        if (disposeImmediately)
            child.dispose()

        requestLayout()
        child.layoutPosition = null
        childRenderGroup?.onStructureChanged()

        return true
    }

    override fun measureContent(constraints: Constraints): Vector2 {
        if (children.isEmpty()) return Zero

        var width = 0f
        var height = 0f

        val childConstraints = constraints.loosen()

        for (child in children) {
            val [childWidth, childHeight] = child.measure(childConstraints)
            width = max(width, childWidth)
            height = max(height, childHeight)
        }

        return Vector2(width, height)
    }

    override fun updateChildrenLayout(): Unit {
        for (child in children)
            child.updateLayout()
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

    override fun onInvalidate(invalidation: Invalidation): Boolean {
        val invalidation = invalidation - Invalidation.RenderPipe

        if (invalidation == None)
            return false

        var childInvalidation = Invalidation.None
        if (invalidation.hasAny(Invalidation.Transform + Invalidation.DrawSize + Invalidation.Parent))
            childInvalidation += Invalidation.Transform
        if (invalidation.hasAny(Invalidation.Color + Invalidation.Parent))
            childInvalidation += Invalidation.Color

        if (childInvalidation == None)
            return false

        var anyInvalidated = false

        // TODO: optimization: stop here if we're a render group, so moving one doesn't rewrite its children's vertices;
        //  needs globalTransform / globalColor / screenSpaceDrawQuad to be derived from the group instead of cached
        children.fastForEach {
            if (it.invalidate(childInvalidation))
                anyInvalidated = true
        }

        return anyInvalidated
    }

    companion object {
        inline operator fun invoke(init: (@DrawableDsl Container).() -> Unit): Container = Container().apply(init)
    }
}
