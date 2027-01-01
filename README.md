<p align="center">
  <a href="https://osucad.com">
    <img width="200" src="docs/logo-text.png">
  </a>
</p>

<p align="center">
  <a href="https://ko-fi.com/maarvin"><img src="https://img.shields.io/badge/Kofi-F16061.svg?logo=ko-fi&logoColor=white" alt="Kofi"></a>
  <a href="https://discord.gg/JYFTaYDSC6"><img src="https://img.shields.io/badge/chat-discord-blue?style=flat&logo=discord" alt="discord chat"></a>
  <a href="https://github.com/minetoblend/osucad" target="__blank"><img alt="GitHub stars" src="https://img.shields.io/github/stars/minetoblend/osucad?style=social"></a>
</p>

<p align="center">
a third party beatmap editor for <a href="https://osu.ppy.sh">osu!</a> with multiplayer support.
</p>

## Project status

This branch is a rewrite of osucad in Kotlin Multiplatform and is in early development.

The editor currently hosted at https://osucad.com is in maintenance mode, and will eventually be
replaced by this project once it supports multiplayer.

## Setup

```
git clone https://github.com/minetoblend/osucad.git
cd osucad

./gradlew :framework-playground:wasmJsBrowserDevelopmentRun
```

## Project structure

```tree
framework-core          # Game engine that powers the project
framework-playground    # Sandbox for testing the engine in the browser
```

## Support this project

If you like this project, please consider supporting it on [Kofi](https://ko-fi.com/maarvin).

## License

Copyright (C) 2026 Marvin Schürz

osucad is licensed under the [GNU Affero General Public License v3.0 only](LICENSE).

The reactivity system in `framework-core/src/commonMain/kotlin/com/osucad/framework/reactivity`
is a port of [alien-signals](https://github.com/stackblitz/alien-signals) by Johnson Chu,
licensed under the MIT License (see `ALIEN_SIGNALS_LICENSE` in that directory).

The multi-channel distance field generation in
`framework-core/src/commonMain/kotlin/com/osucad/framework/graphics/text` is a port of parts of
[msdfgen](https://github.com/Chlumsky/msdfgen) by Viktor Chlumsky,
licensed under the MIT License (see `MSDFGEN_LICENSE` in that directory).
