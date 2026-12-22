// SPDX-License-Identifier: AGPL-3.0-only AND MIT
// SPDX-FileCopyrightText: 2026 Marvin Schürz
// SPDX-FileCopyrightText: 2024-present Johnson Chu
// Ported from alien-signals (github.com/stackblitz/alien-signals, commit 113f581);
// see ALIEN_SIGNALS_LICENSE in this directory

package com.osucad.framework.reactivity

class Link(
    var version: Int,
    var dep: ReactiveNode,
    var sub: ReactiveNode,
    var prevSub: Link? = null,
    var nextSub: Link? = null,
    var prevDep: Link? = null,
    var nextDep: Link? = null,
)
