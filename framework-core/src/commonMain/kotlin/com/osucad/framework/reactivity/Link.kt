// Ported from alien-signals (github.com/stackblitz/alien-signals, commit 113f581), Copyright (c) 2024-present Johnson Chu, MIT License;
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
