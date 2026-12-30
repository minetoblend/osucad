// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.timing

import kotlin.time.Duration

class Scheduler(
    private var clock: Clock?
) {
    private val runQueue = ArrayDeque<ScheduledTask>()
    private val timedTasks = mutableListOf<ScheduledTask>()
    private val perUpdateTasks = mutableListOf<ScheduledTask>()

    private val tasksToSchedule = mutableListOf<ScheduledTask>()
    private val tasksToRemove = mutableListOf<ScheduledTask>()

    private val currentTime: Milliseconds get() = clock?.time ?: Zero

    fun updateClock(newClock: Clock) {
        if (newClock == clock) return

        if (clock == null) {
            for (s in timedTasks)
                s.executionTime += newClock.time
        }
        clock = newClock
    }


    fun add(task: ScheduledTask): ScheduledTask {
        insertTimedTask(task)
        return task
    }

    fun add(task: () -> Unit): ScheduledTask = add(ScheduledTask(task))

    fun addDelayed(timeUntilRun: Milliseconds, repeat: Boolean = false, block: () -> Unit): ScheduledTask {
        return add(
            ScheduledTask(
                task = block,
                executionTime = currentTime + timeUntilRun,
                repeatInterval = if (repeat) timeUntilRun else ScheduledTask.NO_REPEAT,
            )
        )
    }

    fun addDelayed(timeUntilRun: Duration, repeat: Boolean = false, block: () -> Unit): ScheduledTask =
        addDelayed(timeUntilRun.toMilliseconds(), repeat, block)

    fun addOnce(task: () -> Unit): Boolean {
        if (runQueue.any { it.task == task })
            return false

        enqueue(ScheduledTask(task))
        return true
    }

    private fun enqueue(task: ScheduledTask) {
        runQueue.addLast(task)
    }

    fun update(): Int {
        val hasTimedTasks = timedTasks.isNotEmpty()
        val hasPerUpdateTasks = perUpdateTasks.isNotEmpty()

        if (hasTimedTasks || hasPerUpdateTasks) {
            queueTimedTasks()
            queuePerUpdateTasks()
        }

        val countToRun = runQueue.size
        if (countToRun == 0) return 0

        var countRun = 0
        var task = getNextTask()
        while (task != null) {
            task.runTaskInternal()
            if (++countRun == countToRun) break
            task = getNextTask()
        }
        return countRun
    }

    private fun queueTimedTasks() {
        if (timedTasks.isEmpty()) return

        val currentTimeLocal = currentTime

        for (sd in timedTasks) {
            if (sd.executionTime <= currentTimeLocal) {
                tasksToRemove.add(sd)

                if (sd.cancelled) continue

                if (sd.repeatInterval == Milliseconds.Zero) {
                    perUpdateTasks.add(sd)
                    continue
                }

                if (sd.repeatInterval > Milliseconds.Zero) {
                    sd.setNextExecution(currentTimeLocal)
                    tasksToSchedule.add(sd)
                }

                if (!sd.completed) enqueue(sd)
            }
        }

        for (t in tasksToRemove) timedTasks.remove(t)
        tasksToRemove.clear()

        for (t in tasksToSchedule) insertTimedTask(t)
        tasksToSchedule.clear()
    }

    private fun insertTimedTask(task: ScheduledTask) {
        var index = timedTasks.binarySearch(task)
        if (index < 0) index = -(index + 1)
        timedTasks.add(index, task)
    }

    private fun queuePerUpdateTasks() {
        if (perUpdateTasks.isEmpty()) return

        var i = 0
        while (i < perUpdateTasks.size) {
            val task = perUpdateTasks[i]
            task.setNextExecution(null)

            if (task.cancelled) {
                perUpdateTasks.removeAt(i)
                continue
            }

            enqueue(task)
            i++
        }
    }

    private fun getNextTask(): ScheduledTask? = when {
        runQueue.isNotEmpty() -> runQueue.removeFirst()
        else -> null
    }
}


