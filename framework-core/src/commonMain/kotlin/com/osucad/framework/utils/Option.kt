// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2027 Marvin Schürz

@file:OptIn(ExperimentalContracts::class)

package com.osucad.framework.utils

import kotlin.contracts.ExperimentalContracts
import kotlin.contracts.contract

sealed interface Option<out T>

data class Some<T>(val value: T) : Option<T>

data object None : Option<Nothing>

fun <T> Option<T>.isSome(): Boolean {
    contract {
        returns(true) implies (this@isSome is Some<T>)
        returns(false) implies (this@isSome is None)
    }
    return this is Some
}

fun <T> Option<T>.isNone(): Boolean {
    contract {
        returns(false) implies (this@isNone is Some<T>)
        returns(true) implies (this@isNone is None)
    }
    return this is None
}

fun <T> Option<T>.get(): T = when (this) {
    is Some -> value
    is None -> throw IllegalStateException("Option is None")
}

fun <T> Option<T>.getOrNull(): T? = when (this) {
    is Some -> value
    is None -> null
}

fun <T> Option<T>.getOr(defaultValue: T): T = when (this) {
    is Some -> value
    is None -> defaultValue
}

inline fun <T> Option<T>.getOrElse(defaultValue: () -> T): T = when (this) {
    is Some -> value
    is None -> defaultValue()
}

inline fun <T, U> Option<T>.map(transform: (T) -> U): Option<U> = when (this) {
    is Some -> Some(transform(value))
    is None -> None
}

inline fun <T, U> Option<T>.andThen(transform: (T) -> Option<U>): Option<U> = when (this) {
    is Some -> transform(value)
    is None -> None
}

fun <T : U, U> Option<T>.orElse(other: Option<U>): Option<U> = when (this) {
    is Some -> this
    is None -> other
}

inline fun <T> Option<T>.ifSome(block: (T) -> Unit) {
    if (isSome())
        block(value)
}

inline fun <T> Option<T>.ifNone(block: () -> Unit) {
    if (isNone())
        block()
}

fun <T> T.asSome(): Option<T> = Some(this)
