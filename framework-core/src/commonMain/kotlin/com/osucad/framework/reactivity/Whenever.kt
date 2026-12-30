// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.reactivity

fun whenever(source: () -> Boolean, block: () -> Unit): Effect =
    watch(source, immediate = true) { if (it) block() }

fun whenever(source: ReadonlyRef<Boolean>, block: () -> Unit): Effect =
    watch(source, immediate = true) { if (it) block() }
