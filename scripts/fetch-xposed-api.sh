#!/usr/bin/env bash
# SPDX-License-Identifier: GPL-3.0-or-later
# Fetches the pinned libxposed API, used for compilation only, and prints the path of its jar.
set -euo pipefail
cd "$(dirname -- "${BASH_SOURCE[0]}")/.."
version=101.0.1
aar=build/deps/api-$version.aar
jar=build/deps/libxposed-api-$version.jar
mkdir -p build/deps
curl --fail --silent --show-error --location --proto '=https' --retry 2 \
    "https://repo1.maven.org/maven2/io/github/libxposed/api/$version/api-$version.aar" --output "$aar"
unzip -p "$aar" classes.jar > "$jar"
sha256sum -c scripts/xposed-api.sha256 >&2
printf '%s\n' "$PWD/$jar"
