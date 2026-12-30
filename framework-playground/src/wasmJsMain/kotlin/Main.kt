// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

import com.osucad.framework.platform.WebHost
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch

fun main() {
    MainScope().launch {
        WebHost(PlaygroundGame(), "canvas").run()
    }
}
