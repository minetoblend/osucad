// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.reactivity

import kotlinx.coroutines.*

class AsyncComputed<T> internal constructor(
    ref: ReadonlyRef<T>,
    val isLoading: ReadonlyRef<Boolean>,
    val error: ReadonlyRef<Throwable?>,
) : ReadonlyRef<T> by ref

fun <T> computedAsync(
    scope: CoroutineScope,
    initialValue: T,
    block: suspend CoroutineScope.() -> T,
): AsyncComputed<T> {
    val ref = Ref(initialValue)
    val isLoading = Ref(false)
    val error: Ref<Throwable?> = Ref(null)

    var job: Job? = null

    val cleanup: CleanupFn = { job?.cancel() }

    effectWithCleanup {
        job = scope.launch(
            start = CoroutineStart.UNDISPATCHED,
        ) {
            try {
                isLoading.value = true
                val result = block()
                ensureActive()

                batch {
                    ref.value = result
                    error.value = null
                    isLoading.value = false
                }
            } catch (e: Throwable) {
                ensureActive()
                batch {
                    error.value = e
                    isLoading.value = false
                }
            }
        }

        cleanup
    }

    return AsyncComputed(ref, isLoading, error)
}
