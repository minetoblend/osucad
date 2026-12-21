package com.osucad.framework.utils

interface Disposable : AutoCloseable {
    val isDisposed: Boolean
    fun dispose()

    override fun close() = dispose()
}

inline fun Disposable.throwIfDisposed(
    reason: () -> String = { "Object ${this::class.simpleName} is disposed" }
) {
    if (isDisposed)
        throw ObjectDisposedException(reason())
}

class ObjectDisposedException(message: String?) : IllegalStateException(message)