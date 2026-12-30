// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics

import com.osucad.framework.utils.fastForEach
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Runnable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.getOrElse
import kotlin.coroutines.CoroutineContext

class FrameDispatcher : CoroutineDispatcher() {
    private val queue = Channel<Runnable>(Channel.UNLIMITED)

    override fun dispatch(context: CoroutineContext, block: Runnable) {
        queue.trySend(block)
    }

    private fun collectQueuedTasks(): List<Runnable> {
        val queued = mutableListOf<Runnable>()

        while (true) {
            val block = queue
                .tryReceive()
                .getOrElse { return queued }

            queued += block
        }
    }

    fun update() {
        val queued = collectQueuedTasks()
        queued.fastForEach { it.run() }
    }
}
