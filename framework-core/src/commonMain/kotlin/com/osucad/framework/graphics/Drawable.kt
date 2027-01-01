// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics

import com.osucad.framework.di.DependencyContainer
import com.osucad.framework.di.InjectedProperty
import com.osucad.framework.di.dependencyKeyOf
import com.osucad.framework.di.find
import com.osucad.framework.events.Event
import com.osucad.framework.events.EventSource
import com.osucad.framework.graphics.effects.Effect
import com.osucad.framework.graphics.layout.LayoutNode
import com.osucad.framework.graphics.layout.LayoutSize
import com.osucad.framework.graphics.rendering.RenderGroup
import com.osucad.framework.graphics.rendering.pipes.RenderPipeKey
import com.osucad.framework.input.InputEvent
import com.osucad.framework.input.InputHook
import com.osucad.framework.input.InputManager
import com.osucad.framework.input.PointerEvent
import com.osucad.framework.math.*
import com.osucad.framework.math.Rectangle.Companion.transformRect
import com.osucad.framework.reactivity.EffectScope
import com.osucad.framework.reactivity.EffectScopeInterceptor
import com.osucad.framework.timing.FrameBasedClock
import com.osucad.framework.timing.Milliseconds
import com.osucad.framework.timing.Scheduler
import com.osucad.framework.utils.Disposable
import com.osucad.framework.utils.throwIfDisposed
import kotlinx.coroutines.*
import kotlin.coroutines.ContinuationInterceptor
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.math.min
import kotlin.reflect.typeOf

private val sharedMatrix = Matrix()

abstract class Drawable : LayoutNode(), Disposable {
    internal open var renderGroup: RenderGroup? = null
        set(value) {
            field = value
            updated = false
            value?.onChildUpdate(this)
        }

    internal var _parent: Container? = null
        set(value) {
            field = value
            invalidate(Parent)
        }

    public override val parent: Container? get() = _parent

    private var _clock: FrameBasedClock? = null

    private var _customClock: FrameBasedClock? = null

    open var clock: FrameBasedClock
        get() = _clock ?: error("Drawable has not been loaded yet")
        set(value) {
            _customClock = value
            updateClock(value)
        }

    private fun updateClock(clock: FrameBasedClock) {
        _clock = _customClock ?: clock
        _scheduler?.updateClock(_clock!!)
    }

    var processCustomClock: Boolean = false

    val time: Milliseconds get() = clock.time
    val elapsed: Milliseconds get() = clock.elapsed

    private var _scheduler: Scheduler? = null

    val scheduler: Scheduler
        get() = _scheduler ?: Scheduler(_clock).also { _scheduler = it }

    var loadState: LoadState = NotLoaded
        private set

    private var layoutMembers: LayoutMember? = null

    protected fun <T : LayoutMember> addLayout(member: T): T {
        check(loadState == NotLoaded) { "Cannot add layout members to loaded drawable" }
        member.next = layoutMembers
        layoutMembers = member
        return member
    }

    var dependencies: DependencyContainer? = null
        private set

    protected inline fun <reified T> inject(): InjectedProperty<T> =
        InjectedProperty(dependencyKeyOf<T>(), required = !typeOf<T>().isMarkedNullable)

    internal fun load(clock: FrameBasedClock, dependencies: DependencyContainer) {
        val scope = CoroutineScope(EmptyCoroutineContext)
        var outcome: Result<Unit>? = null
        val job = scope.launch(start = UNDISPATCHED) {
            outcome = runCatching { loadAsync(clock, dependencies) }
        }
        if (!job.isCompleted) {
            job.cancel()
            error(
                "Cannot synchronously load $this: its load function suspended. " +
                        "Load it via loadAsync.",
            )
        }
        outcome!!.getOrThrow()
    }

    private var loadJob: Job? = null

    private var _effectScope: EffectScope? = null

    private val effectScope: EffectScope
        get() = _effectScope ?: error("cannot use effectScope before load")

    private var _coroutineScope: CoroutineScope? = null

    val coroutineScope: CoroutineScope
        get() = _coroutineScope ?: createCoroutineScope().also { _coroutineScope = it }

    open var effects: List<Effect> = emptyList()
        set(value) {
            field = value
            renderGroup?.onStructureChanged()
        }

    private fun createCoroutineScope(): CoroutineScope {
        val dependencies = dependencies ?: error("cannot use coroutineScope before load")
        val dispatcher = dependencies.find<CoroutineDispatcher>() ?: error("no CoroutineDispatcher provided")
        return CoroutineScope(dispatcher + SupervisorJob()).also { if (isDisposed) it.cancel() }
    }

    internal suspend fun loadAsync(clock: FrameBasedClock, dependencies: DependencyContainer) {
        if (loadState > NotLoaded)
            return

        throwIfDisposed()

        loadState = Loading
        updateClock(clock)
        this.dependencies = dependencies
        val scope = EffectScope(detached = true).also { _effectScope = it }

        coroutineScope {
            val current = currentCoroutineContext()[ContinuationInterceptor]
            val interceptor = current as? EffectScopeInterceptor ?: EffectScopeInterceptor(current)

            scope.run {
                loadJob = launch(context = interceptor + scope, start = UNDISPATCHED) {
                    load()
                    loadAsyncComplete()
                }
            }
            loadJob?.join()
            loadJob = null
        }

        loadState = Ready
    }

    fun invalidate(invalidation: Invalidation): Boolean {
        var anyInvalidated = false

        renderGroup?.onChildUpdate(this)

        layoutMembers.forEach {
            if (it.invalidate(invalidation))
                anyInvalidated = true
        }

        if (onInvalidate(invalidation))
            anyInvalidated = true

        return anyInvalidated
    }

    protected open fun onInvalidate(invalidation: Invalidation): Boolean = false

    protected open suspend fun load() {}

    /** hook that gets called immediately after [load] has completed */
    protected open suspend fun loadAsyncComplete() {}

    /** hook that gets called on the first update after [load] has completed */
    protected open fun loadComplete() {}

    protected open fun update() {}

    open fun updateSubTree(): Boolean {
        if (!visible)
            return false

        throwIfDisposed()
        check(loadState >= Ready) { "Drawable has not been loaded yet" }

        if (processCustomClock)
            _customClock?.processFrame()

        if (loadState == Ready) {
            loadState = Loaded
            effectScope.run {
                loadComplete()
            }
        }

        _scheduler?.update()
        update()
        return true
    }

    open val renderPipe: RenderPipeKey<*>? get() = null

    var position: Vector2 = Vector2.Zero
        set(value) {
            if (field == value) return

            field = value
            invalidate(Transform)
        }

    internal var updated = false

    var x
        get() = position.x
        set(value) {
            position = position.copy(x = value)
        }

    var y
        get() = position.y
        set(value) {
            position = position.copy(y = value)
        }


    var size: LayoutSize
        get() = LayoutSize(width, height)
        set(value) {
            width = value.width
            height = value.height
        }

    var rotation: Angle = Zero
        set(value) {
            if (field == value) return

            field = value
            invalidate(Transform)
        }

    var scale: Vector2 = One
        set(value) {
            if (field == value) return

            field = value
            invalidate(Transform)
        }

    var shear: Vector2 = Zero
        set(value) {
            if (field == value) return
            field = value
            invalidate(Transform)
        }

    var origin: Vector2 = Zero
        set(value) {
            if (field == value) return

            field = value
            invalidate(Transform)
        }

    val originPosition: Vector2
        get() = origin * drawSize

    var color: Color4 = White
        set(value) {
            if (field == value) return

            field = value
            invalidate(Color)
        }

    var alpha: Float = 1f
        set(value) {
            if (field == value) return

            require(value >= 0) { "Alpha must be positive (was $value)" }

            field = min(value, 1f)
            invalidate(Color)
        }

    private val globalBlendModeBacking = addLayout(LayoutValue<BlendMode>(Invalidation.Color + Invalidation.Parent))

    val globalBlendMode: BlendMode
        get() = globalBlendModeBacking.compute {
            when (blendMode) {
                Inherit -> parent?.globalBlendMode ?: Normal
                else -> blendMode
            }
        }

    var blendMode: BlendMode = Inherit
        set(value) {
            if (field == value)
                return

            field = value
            invalidate(Color)
        }

    var visible: Boolean = true
        set(value) {
            if (field == value) return
            field = value
            renderGroup?.onStructureChanged()
        }

    override fun onDrawSizeChanged() {
        invalidate(DrawSize)
    }

    override fun onLayoutPositionChanged() {
        invalidate(Transform)
    }

    val globallyVisible: Boolean
        get() {
            var current: Drawable? = this
            while (current != null) {
                if (!current.visible)
                    return false

                current = current.parent
            }
            return true
        }

    val drawPosition: Vector2
        get() = when (val layoutPos = layoutPosition) {
            null -> position + marginOffset
            else -> position + layoutPos + originPosition + marginOffset
        }

    @Suppress("DestructuringDeclaration")
    private val localTransform: Matrix
        get() {
            val origin = originPosition
            val position = drawPosition

            return sharedMatrix.setTransform(
                x = position.x,
                y = position.y,
                pivotX = origin.x,
                pivotY = origin.y,
                scaleX = scale.x,
                scaleY = scale.y,
                rotation = rotation,
                shearX = -shear.x,
                shearY = -shear.y,
            )
        }

    private val groupTransformBacking =
        addLayout(LayoutValue<Matrix>(Invalidation.Transform + Invalidation.DrawSize + Invalidation.Parent))
    private val globalTransformBacking =
        addLayout(LayoutValue<Matrix>(Invalidation.Transform + Invalidation.DrawSize + Invalidation.Parent))

    open val groupTransform: Matrix
        get() = groupTransformBacking.compute {
            when (val parent = parent) {
                null -> localTransform.copy()
                else -> parent.groupTransform.copy().append(localTransform)
            }
        }

    val globalTransform: Matrix
        get() = globalTransformBacking.compute {
            when (val parent = parent) {
                null -> localTransform.copy()
                else -> parent.globalTransform.copy().append(localTransform)
            }
        }

    fun toScreenSpace(v: Vector2) = globalTransform.transformPoint(v)
    fun toLocalSpace(v: Vector2) = globalTransform.transformPointInverse(v)
    fun toSpaceOfOtherDrawable(v: Vector2, drawable: Drawable) = drawable.toLocalSpace(toScreenSpace(v))

    private val groupSpaceDrawQuadBacking =
        addLayout(LayoutValue<Quad>(Invalidation.Transform + Invalidation.DrawSize + Invalidation.Parent))
    private val screenSpaceDrawQuadBacking =
        addLayout(LayoutValue<Quad>(Invalidation.Transform + Invalidation.DrawSize + Invalidation.Parent))

    val screenSpaceDrawQuad
        get() = screenSpaceDrawQuadBacking.compute {
            globalTransform.transformRect(Rectangle(Zero, drawSize))
        }

    val groupSpaceDrawQuad
        get() = groupSpaceDrawQuadBacking.compute {
            groupTransform.transformRect(Rectangle(Zero, drawSize))
        }

    private val globalColorAlphaBacking = addLayout(LayoutValue<Color4>(Invalidation.Color + Invalidation.Parent))
    private val groupColorAlphaBacking = addLayout(LayoutValue<Color4>(Invalidation.Color + Invalidation.Parent))

    val globalColorAlpha: Color4
        get() = globalColorAlphaBacking.compute {
            when (val parent = parent) {
                null -> color
                else -> parent.globalColorAlpha * color
            }.multiplyAlpha(alpha)
        }

    open val groupColorAlpha: Color4
        get() = groupColorAlphaBacking.compute {
            when (val parent = parent) {
                null -> color
                else -> parent.groupColorAlpha * color
            }.multiplyAlpha(alpha)
        }

    open operator fun contains(screenSpacePosition: Vector2): Boolean =
        toLocalSpace(screenSpacePosition) in Rectangle(Zero, drawSize)

    var requestsPositionalInputSubtree: Boolean = false
        internal set(value) {
            if (value == field)
                return

            field = value
            if (value)
                parent?.let { it.requestsPositionalInputSubtree = true }
        }

    var requestsPositionalInput: Boolean = false
        set(value) {
            field = value
            if (value)
                requestsPositionalInputSubtree = true
        }

    var onPointerEvent: InputHook<PointerEvent>? = null
        set(value) {
            field = value
            requestsPositionalInput = true
        }

    var onPointerDown: InputHook<PointerEvent>? = null
        set(value) {
            field = value
            requestsPositionalInput = true
        }

    var onPointerUp: InputHook<PointerEvent>? = null
        set(value) {
            field = value
            requestsPositionalInput = true
        }

    var onPointerMove: InputHook<PointerEvent>? = null
        set(value) {
            field = value
            requestsPositionalInput = true
        }

    var onClick: InputHook<PointerEvent>? = null
        set(value) {
            field = value
            requestsPositionalInput = true
        }

    var onHover: InputHook<PointerEvent>? = null
        set(value) {
            field = value
            requestsPositionalInput = true
        }

    var onHoverLost: InputHook<PointerEvent>? = null
        set(value) {
            field = value
            requestsPositionalInput = true
        }

    var isHovered = false
        internal set

    internal fun handle(event: InputEvent) {
        when (event) {
            is PointerEvent -> {
                if (event.type == Leave)
                    return

                onPointerEvent?.handle(event)
                if (event.isConsumed)
                    return

                when (event.type) {
                    Down -> onPointerDown?.handle(event)
                    Up -> onPointerUp?.handle(event)
                    Move -> onPointerMove?.handle(event)
                    Click -> onClick?.handle(event)
                    Hover -> onHover?.handle(event)
                    HoverLost -> onHoverLost?.handle(event)
                }
            }
        }
    }

    internal open fun buildPositionalInputQueue(screenSpacePosition: Vector2, queue: MutableList<Drawable>): Boolean {
        if (!requestsPositionalInput || !visible)
            return false

        if (screenSpacePosition !in this)
            return false

        queue += this

        return true
    }

    inline fun <reified T : Container> findClosestParent(): T? {
        var current = parent
        while (current != null) {
            if (current is T)
                return current
            current = current.parent
        }
        return null
    }

    fun getContainingInputManager(): InputManager? = findClosestParent<InputManager>()

    fun isRootedAt(container: Container): Boolean {
        var current = parent
        while (current != null) {
            if (current == container)
                return true
            current = current.parent
        }
        return false
    }

    val onDispose: EventSource<Drawable>
        field = Event()

    final override var isDisposed: Boolean = false
        private set

    override fun dispose() {
        if (isDisposed)
            return

        isDisposed = true
        loadJob?.cancel()
        _effectScope?.dispose()
        _coroutineScope?.cancel()
        doDispose()
        onDispose(this)
    }

    protected open fun doDispose() {}
}
