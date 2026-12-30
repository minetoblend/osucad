// SPDX-License-Identifier: AGPL-3.0-only AND MIT
// SPDX-FileCopyrightText: 2026 Marvin Schürz
// SPDX-FileCopyrightText: 2024-present Johnson Chu
// Ported from alien-signals (github.com/stackblitz/alien-signals, commit 113f581);
// see ALIEN_SIGNALS_LICENSE in this directory

package com.osucad.framework.reactivity

import com.osucad.framework.reactivity.ReactiveFlags.Companion.Mutable
import com.osucad.framework.reactivity.ReactiveFlags.Companion.Pending
import com.osucad.framework.reactivity.ReactiveFlags.Companion.Recursed
import com.osucad.framework.reactivity.ReactiveFlags.Companion.RecursedCheck
import com.osucad.framework.reactivity.ReactiveFlags.Companion.Recursion
import com.osucad.framework.reactivity.ReactiveFlags.Companion.Watching

internal var cycle = 0
internal var runDepth = 0
@PublishedApi
internal var batchDepth = 0
internal var notifyIndex = 0

internal val queued = mutableListOf<Effect>()

internal var activeSub: ReactiveNode? = null
    private set

@PublishedApi
internal fun setActiveSub(sub: ReactiveNode?): ReactiveNode? {
    val prevSub = activeSub
    activeSub = sub
    return prevSub
}


internal fun link(dep: ReactiveNode, sub: ReactiveNode, version: Int) {
    val prevDep = sub.depsTail
    if (prevDep != null && prevDep.dep == dep)
        return

    val nextDep = if (prevDep != null) prevDep.nextDep else sub.deps
    if (nextDep != null && nextDep.dep == dep) {
        nextDep.version = version
        sub.depsTail = nextDep
        return
    }

    val prevSub = dep.subsTail
    if (prevSub != null && prevSub.version == version && prevSub.sub == sub)
        return

    val newLink = Link(
        version = version,
        dep = dep,
        sub = sub,
        prevDep = prevDep,
        nextDep = nextDep,
        prevSub = prevSub,
        nextSub = null,
    )

    sub.depsTail = newLink
    dep.subsTail = newLink

    if (nextDep != null)
        nextDep.prevDep = newLink

    if (prevDep != null)
        prevDep.nextDep = newLink
    else
        sub.deps = newLink

    if (prevSub != null)
        prevSub.nextSub = newLink
    else
        dep.subs = newLink
}

internal fun unlink(link: Link, sub: ReactiveNode = link.sub): Link? {
    (val dep, val prevDep, val nextDep, val nextSub, val prevSub) = link
    if (nextDep != null)
        nextDep.prevDep = prevDep
    else
        sub.depsTail = prevDep

    if (prevDep != null)
        prevDep.nextDep = nextDep
    else
        sub.deps = nextDep

    if (nextSub != null)
        nextSub.prevSub = prevSub
    else
        dep.subsTail = prevSub

    if (prevSub != null)
        prevSub.nextSub = nextSub
    else if (nextSub.also { dep.subs = it } == null)
        dep.unwatched()

    return nextDep
}

private class Stack<T>(
    val value: T,
    val prev: Stack<T>?,
)

internal fun propagate(link: Link, innerWrite: Boolean) {


    var link: Link = link
    var next = link.nextSub
    var stack: Stack<Link?>? = null

    top@ while (true) {
        val sub = link.sub
        val flags = markPending(link, innerWrite)

        if (Watching in flags)
            sub.schedule()

        if (Mutable in flags) {
            val subSubs = sub.subs
            if (subSubs != null) {
                link = subSubs
                val nextSub = subSubs.nextSub
                if (nextSub != null) {
                    stack = Stack(next, stack)
                    next = nextSub
                }
                continue
            }
        }

        next?.let {
            link = it
            next = it.nextSub
            continue
        }

        while (stack != null) {
            val v = stack.value
            stack = stack.prev

            if (v != null) {
                link = v
                next = link.nextSub
                continue@top
            }
        }

        break
    }
}

private fun markPending(link: Link, innerWrite: Boolean): ReactiveFlags {
    val sub = link.sub
    val flags = sub.flags
    return when {
        flags.hasNone(Recursion + Stale) -> {
            sub.flags = flags + Pending + (if (innerWrite) Recursed else None)
            flags
        }

        flags.hasNone(Recursion) -> None
        flags.hasNone(RecursedCheck) -> {
            sub.flags = (flags - Recursed) + Pending
            flags
        }

        flags.hasNone(Stale) && isValidLink(link, sub) -> {
            sub.flags = flags + Recursed + Pending
            flags and Mutable
        }

        else -> None
    }
}

private fun isValidLink(checkLink: Link, sub: ReactiveNode): Boolean {
    var link = sub.depsTail
    while (link != null) {
        if (link == checkLink)
            return true

        link = link.prevDep
    }
    return false
}

@PublishedApi
internal fun flush() {
    try {
        while (notifyIndex < queued.size) {
            val effect = queued[notifyIndex++]
            effect.run()
        }
    } finally {
        while (notifyIndex < queued.size) {
            val effect = queued[notifyIndex++]
            effect.flags += Watching + Recursed
        }
        queued.clear()
        notifyIndex = 0
    }
}

internal fun checkDirty(link: Link, sub: ReactiveNode): Boolean {
    var link = link
    var sub = sub

    var stack: Stack<Link>? = null
    var checkDepth = 0
    var dirty = false

    top@ do {
        val dep = link.dep
        val flags = dep.flags

        if (Dirty in sub.flags) {
            dirty = true
        } else if (Mutable + Dirty in flags) {
            val subs = dep.subs!!
            if (dep.update()) {
                if (subs.nextSub != null) {
                    shallowPropagate(subs)
                }
                dirty = true
            }
        } else if ((Mutable + Pending) in flags) {
            stack = Stack(link, stack)
            link = dep.deps!!
            sub = dep
            ++checkDepth
            continue
        }

        if (!dirty) {
            val nextDep = link.nextDep
            if (nextDep != null) {
                link = nextDep
                continue
            }
        }

        while (checkDepth-- != 0) {
            link = stack!!.value
            stack = stack.prev
            if (dirty) {
                val subs = sub.subs!!
                if (sub.update()) {
                    if (subs.nextSub != null) {
                        shallowPropagate(subs)
                    }
                    sub = link.sub
                    continue
                }
                dirty = false
            } else {
                sub.flags -= Pending
            }
            sub = link.sub
            val nextDep = link.nextDep
            if (nextDep != null) {
                link = nextDep
                continue@top
            }
        }

        return dirty && sub.flags != None
    } while (true)
}

internal fun shallowPropagate(link: Link) {
    var link = link
    while (true) {
        val sub = link.sub
        val flags = sub.flags
        if ((flags and (Pending + Dirty)) == Pending) {
            sub.flags = flags + Dirty
            if ((flags and (Watching + RecursedCheck)) == Watching) {
                sub.schedule()
            }
        }

        val nextSub = link.nextSub
        if (nextSub != null)
            link = nextSub
        else
            break
    }
}

internal fun purgeDeps(sub: ReactiveNode) {
    val depsTail = sub.depsTail
    var dep = if (depsTail != null) depsTail.nextDep else sub.deps
    while (dep != null) {
        dep = unlink(dep, sub)
    }
}

internal fun disposeAllDepsInReverse(sub: ReactiveNode) {
    var link = sub.depsTail
    while (link != null) {
        val prev = link.prevDep
        unlink(link, sub);
        link = prev;
    }
}

inline fun <T> batch(crossinline block: () -> T): T {
    batchDepth++
    try {
        return block()
    } finally {
        if (--batchDepth == 0) flush()
    }
}
