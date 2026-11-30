#!/bin/sh
# SPDX-License-Identifier: GPL-3.0-only
# RAFCODEPHI — differential host and cross-link gate; COPYING.
set -eu
cd "$(dirname "$0")/.."
tmp="$(mktemp -d)"
trap 'rm -rf "$tmp"' EXIT HUP INT TERM
c=app/src/main/cpp/freestanding/rafmatrix
j=app/src/main/java/com/termux/app/rafmatrix
javac --release 8 -Xlint:all,-options -Werror -d "$tmp" "$j"/*.java tests/rafmatrix/RAFMatrixDump.java
java -cp "$tmp" RAFMatrixDump > "$tmp/java.hex"
cc -std=c11 -Wall -Wextra -Werror -O2 -I"$c" "$c/rafmatrix_word.c" "$c/rafmatrix_engine.c" "$c/rafmatrix_fixture.c" tests/rafmatrix/rafmatrix_c_selftest.c -o "$tmp/c-host"
"$tmp/c-host" > "$tmp/c.hex"
cmp "$tmp/java.hex" "$tmp/c.hex"
echo 'PASS_SCOPED 64/64 words Java/C host, eight operations'
clang -target aarch64-linux-android21 -march=armv8-a -std=c11 -O2 -Wall -Wextra -Werror -ffreestanding -nostdinc -fno-builtin -fno-stack-protector -fno-unwind-tables -fno-asynchronous-unwind-tables -ffunction-sections -fdata-sections -fPIE -nostdlib -fuse-ld=lld -Wl,-static,-pie,-e,_start,--gc-sections,--build-id=none -Wl,-z,max-page-size=16384 "$c/rafmatrix_word.c" "$c/rafmatrix_engine.c" "$c/rafmatrix_fixture.c" "$c/rafmatrix_entry_arm64.S" -o "$tmp/rafmatrix-aarch64"
readelf -hW "$tmp/rafmatrix-aarch64" | grep -E 'Machine:.*AArch64'
readelf -dW "$tmp/rafmatrix-aarch64" > "$tmp/dynamic"
if grep -q '(NEEDED)' "$tmp/dynamic"; then echo 'FAIL DT_NEEDED'; exit 1; fi
test -z "$(nm -u "$tmp/rafmatrix-aarch64")"
echo 'PASS_SCOPED ARM64 ELF cross-link/no DT_NEEDED/no undefined; device NOT_RUN'
