// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics

import com.osucad.framework.events.Event
import com.osucad.framework.events.EventSource
import com.osucad.framework.graphics.rendering.RenderGroup
import com.osucad.framework.graphics.rendering.pipes.RenderPipeKey
import com.osucad.framework.math.*
import com.osucad.framework.math.Rectangle.Companion.transformRect
import com.osucad.framework.timing.FrameBasedClock
import com.osucad.framework.timing.Milliseconds
import com.osucad.framework.utils.Disposable
import com.osucad.framework.utils.throwIfDisposed
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.coroutines.EmptyCoroutineContext


abstract class Drawable : Disposable {
    internal open var renderGroup: RenderGroup? = null
        set(value) {
            field = value
            updated = false
            value?.onChildUpdate(this)
        }

    var parent: Container? = null
        internal set

    private var _clock: FrameBasedClock? = null

    private var _customClock: FrameBasedClock? = null

    open var clock: FrameBasedClock
        get() = _clock ?: error("Drawable has not been loaded yet")
        set(value) {
            _clock = value
            _customClock = value
        }

    var processCustomClock: Boolean = false

    val time: Milliseconds get() = clock.time
    val elapsed: Milliseconds get() = clock.elapsed

    var loadState: LoadState = NotLoaded
        private set

    internal fun load(clock: FrameBasedClock /* TODO: dependencies: DependencyContainer */) {
        val scope = CoroutineScope(EmptyCoroutineContext)
        var outcome: Result<Unit>? = null
        val job = scope.launch(start = UNDISPATCHED) {
            outcome = runCatching { loadAsync(clock) }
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

    internal suspend fun loadAsync(clock: FrameBasedClock /* TODO: dependencies: DependencyContainer */) {
        if (loadState > NotLoaded)
            return

        throwIfDisposed()

        loadState = Loading
        _clock = _customClock ?: clock

        coroutineScope {
            loadJob = launch(start = UNDISPATCHED) {
                load()
                loadAsyncComplete()
            }
            loadJob?.join()
            loadJob = null
        }

        loadState = Loaded
    }

    protected open suspend fun load() {}

    /** hook that gets called immediately after [load] has completed */
    protected open suspend fun loadAsyncComplete() {}

    protected open fun update() {}

    open fun updateSubTree(): Boolean {
        throwIfDisposed()
        check(loadState == Loaded) { "Drawable has not been loaded yet" }

        if (processCustomClock)
            _customClock?.processFrame()

        update()
        return true
    }

    open val renderPipe: RenderPipeKey<*>? get() = null

    var position: Vector2 = Vector2.Zero
        set(value) {
            field = value
            onTransformsChanged()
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

    var size: Vector2 = Vector2.Zero
        set(value) {
            field = value
            onTransformsChanged()
        }

    var width
        get() = size.x
        set(value) {
            size = size.copy(x = value)
        }

    var height
        get() = size.y
        set(value) {
            size = size.copy(y = value)
        }

    var rotation: Angle = Zero
        set(value) {
            field = value
            onTransformsChanged()
        }

    var scale: Vector2 = One
        set(value) {
            field = value
            onTransformsChanged()
        }

    var origin: Vector2 = Zero
        set(value) {
            field = value
            onTransformsChanged()
        }

    val originPosition: Vector2
        get() = origin * size

    var color: Color4 = White
        set(value) {
            field = value
            onTransformsChanged()
        }

    val localTransform: Matrix
        get() {
            val origin = originPosition

            return Matrix.Identity
                .translate(-origin.x, -origin.y)
                .scale(scale)
                .rotate(rotation)
                .translate(position)
        }

    open val groupTransform: Matrix
        get() = when (val parent = parent) {
            null -> localTransform
            else -> parent.groupTransform.copy().append(localTransform)
        }

    val globalTransform: Matrix
        get() = when (val parent = parent) {
            null -> localTransform
            else -> parent.globalTransform.copy().append(localTransform)
        }

    val screenSpaceDrawQuad get() = globalTransform.transformRect(Rectangle(0f, 0f, width, height))

    val groupSpaceDrawQuad get() = groupTransform.transformRect(Rectangle(0f, 0f, width, height))

    val globalColor: Color4
        get() = when (val parent = parent) {
            null -> color
            else -> parent.globalColor * color
        }

    open val groupColor: Color4
        get() = when (val parent = parent) {
            null -> color
            else -> parent.groupColor * color
        }

    open fun onTransformsChanged() {
        renderGroup?.onChildUpdate(this)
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
        doDispose()
        onDispose(this)
    }

    protected open fun doDispose() {}
}