#!/usr/bin/env bash
# SPDX-License-Identifier: AGPL-3.0-only
# SPDX-FileCopyrightText: 2027 Marvin Schürz

# Downloads Nunito Sans and removes everything from it that we don't use.
# Requires fontTools (https://github.com/fonttools/fonttools), last used with 4.69.1

set -euo pipefail

output="$(dirname "$(realpath "$0")")/src/wasmJsMain/resources/fonts/NunitoSans-Variable.ttf"
revision=8b0a1d0f5983c89bc2b93f1b5fb55f9e252744b5
url="https://raw.githubusercontent.com/google/fonts/$revision/ofl/nunitosans/NunitoSans%5BYTLC,opsz,wdth,wght%5D.ttf"

characters=(
    U+0020-007E # ASCII
    U+00A0-017F # accented latin letters
    U+0400-045F # cyrillic
    U+0490-0491 # ukrainian Ґ
    U+2010-2027 # dashes, quotes, bullet, ellipsis
    U+2030-203A # per mille, primes, single angle quotes
    U+20AC      # €
    U+2122      # ™
    U+2212      # minus
)

temp="$(mktemp -d)"
trap 'rm -rf "$temp"' EXIT

curl -sSf -o "$temp/full.ttf" "$url"

# the weight is the only axis we use, the others get fixed at their defaults
fonttools varLib.instancer -q "$temp/full.ttf" wdth=100 opsz=12 YTLC=500 -o "$temp/weight.ttf"

pyftsubset "$temp/weight.ttf" \
    --unicodes="$(IFS=,; echo "${characters[*]}")" \
    --layout-features=kern,mark,mkmk,ccmp,locl,tnum \
    --output-file="$output"

ls -l "$output"
