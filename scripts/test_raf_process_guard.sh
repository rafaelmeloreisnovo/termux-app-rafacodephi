#!/bin/sh
# SPDX-License-Identifier: GPL-3.0-only
set -eu
cd "$(dirname "$0")/.."
tmp="$(mktemp -d)"
trap 'rm -rf "$tmp"' EXIT HUP INT TERM
javac --release 8 -Xlint:all,-options -Werror -d "$tmp" app/src/main/java/com/termux/app/benchmark/RAFProcessGuard.java tests/rafmatrix/RAFProcessGuardSelftest.java
java -cp "$tmp" RAFProcessGuardSelftest
