// SPDX-License-Identifier: AGPL-3.0-only AND MIT
// SPDX-FileCopyrightText: 2026 Marvin Schürz
// SPDX-FileCopyrightText: 2024-present Johnson Chu
// Ported from alien-signals (github.com/stackblitz/alien-signals, commit 113f581);
// see ALIEN_SIGNALS_LICENSE in this directory

package com.osucad.framework.reactivity

abstract class ReactiveNode(
    internal var deps: Link? = null,
    internal var depsTail: Link? = null,
    internal var subs: Link? = null,
    internal var subsTail: Link? = null,
    internal var flags: ReactiveFlags = None,
) {
    open fun schedule() {}

    open fun update(): Boolean = false

    open fun unwatched() {}
}

