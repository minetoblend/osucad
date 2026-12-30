// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.timing

class ScheduledTask(
    val task: () -> Unit,
    executionTime: Milliseconds = Milliseconds.MinValue,
    val repeatInterval: Milliseconds = NO_REPEAT,
) : Comparable<ScheduledTask> {
    var executionTime: Milliseconds = executionTime
        internal set

    var state: RunState = Waiting
        private set

    val completed: Boolean get() = state == RunState.Complete
    val cancelled get() = state == RunState.Cancelled

    var performRepeatCatchUpExecutions: Boolean = true

    fun runTask() {
        check(!cancelled) { "Can not run a ScheduledDelegate that has been Cancelled." }
        check(!completed) { "Can not run a ScheduledDelegate that has been already Completed." }
        runTaskInternal()
    }

    internal fun runTaskInternal() {
        if (state != RunState.Waiting) return

        state = RunState.Running
        task.invoke()

        if (state == RunState.Cancelled) return

        state = RunState.Complete
    }

    fun setNextExecution(currentTime: Milliseconds?) {
        if (state == RunState.Cancelled) return

        state = RunState.Waiting

        if (currentTime != null) {
            executionTime += repeatInterval

            if (executionTime < currentTime && !performRepeatCatchUpExecutions)
                executionTime = currentTime + repeatInterval
        }
    }

    fun cancel() {
        state = RunState.Cancelled
    }

    override fun compareTo(other: ScheduledTask): Int =
        if (executionTime == other.executionTime) -1 else executionTime.compareTo(other.executionTime)

    enum class RunState { Waiting, Running, Complete, Cancelled }

    companion object {
        internal val NO_REPEAT: Milliseconds = Milliseconds.MinValue
    }
}
