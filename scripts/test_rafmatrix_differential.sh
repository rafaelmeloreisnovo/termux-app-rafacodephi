#!/bin/sh
# SPDX-License-Identifier: GPL-3.0-only
# RAFCODEPHI — differential host and cross-link gate; COPYING.
set -eu
cd "$(dirname "$0")/.."
tmp="$(mktemp -d)"
trap 'rm -rf "$tmp"' EXIT HUP INT TERM
c=app/src/main/cpp/freestanding/rafmatrix
j=app/src/main/java/com/termux/app/rafmatrix
# Strict PA policy: each production unit is self-contained; validate ABI snapshot.
for unit in word engine fixture; do
 sed -n '/^#ifndef RAFMATRIX_L0_H$/,/^#endif$/p' "$c/rafmatrix_$unit.c" | sed -n '1,/^#endif$/p' > "$tmp/abi-$unit"
 sed -n '/^#ifndef RAFMATRIX_L0_H$/,/^#endif$/p' "$c/rafmatrix.h" > "$tmp/abi-header"
 cmp "$tmp/abi-header" "$tmp/abi-$unit"
done
javac --release 8 -Xlint:all,-options -Werror -d "$tmp" "$j"/*.java tests/rafmatrix/RAFMatrixDump.java
java -cp "$tmp" RAFMatrixDump > "$tmp/java.hex"
cc -std=c11 -Wall -Wextra -Werror -O2 -I"$c" "$c/rafmatrix_word.c" "$c/rafmatrix_engine.c" "$c/rafmatrix_fixture.c" tests/rafmatrix/rafmatrix_c_selftest.c -o "$tmp/c-host"
"$tmp/c-host" > "$tmp/c.hex"
cmp "$tmp/java.hex" "$tmp/c.hex"
echo 'PASS_SCOPED 64/64 words Java/C host, eight operations'
# Separate translation units: scalar comparison cannot be auto-vectorized.
flags="-target aarch64-linux-android21 -march=armv8-a -O2 -Wall -Wextra -Werror -ffreestanding -nostdinc -fno-builtin -fno-stack-protector -fno-unwind-tables -fno-asynchronous-unwind-tables -ffunction-sections -fdata-sections -fPIE"
for unit in word fixture; do
 clang $flags -std=c11 -fno-vectorize -fno-slp-vectorize -c "$c/rafmatrix_$unit.c" -o "$tmp/$unit.o"
done
clang $flags -std=c11 -fno-vectorize -fno-slp-vectorize -c "$c/rafmatrix_engine.c" -o "$tmp/scalar.o"
clang $flags -std=c11 -fno-vectorize -fno-slp-vectorize -DRAF_MATRIX_NEON=1 -c "$c/rafmatrix_engine.c" -o "$tmp/neon-engine.o"
clang $flags -c "$c/rafmatrix_entry_arm64.S" -o "$tmp/entry.o"
clang -target aarch64-linux-android21 -march=armv8-a+simd -c "$c/rafmatrix_neon_arm64.S" -o "$tmp/neon.o"
for mode in scalar neon; do
 if [ "$mode" = scalar ]; then
  objects="$tmp/scalar.o"
 else
  objects="$tmp/neon-engine.o $tmp/neon.o"
 fi
 clang -target aarch64-linux-android21 -nostdlib -fuse-ld=lld -Wl,-static,-pie,--no-dynamic-linker,-e,_start,--gc-sections,--build-id=none -Wl,-z,max-page-size=16384 "$tmp/entry.o" "$tmp/word.o" "$tmp/fixture.o" $objects -o "$tmp/rafmatrix-$mode"
 readelf -hW "$tmp/rafmatrix-$mode" | grep -E 'Machine:.*AArch64'
 readelf -lW "$tmp/rafmatrix-$mode" > "$tmp/program-headers"
 if grep -q INTERP "$tmp/program-headers"; then echo "FAIL PT_INTERP"; exit 1; fi
 readelf -rW "$tmp/rafmatrix-$mode" > "$tmp/relocs"
 if grep -q R_AARCH64_ "$tmp/relocs"; then echo "FAIL runtime relocations without loader"; exit 1; fi
 readelf -dW "$tmp/rafmatrix-$mode" > "$tmp/dynamic"
 if grep -q '(NEEDED)' "$tmp/dynamic"; then echo 'FAIL DT_NEEDED'; exit 1; fi
 test -z "$(nm -u "$tmp/rafmatrix-$mode")"
 echo "PASS_SCOPED $mode ARM64 cross-link/no DT_NEEDED/no undefined"
done
if command -v qemu-aarch64 >/dev/null 2>&1; then
 timeout 10s qemu-aarch64 "$tmp/rafmatrix-scalar"
 timeout 10s qemu-aarch64 "$tmp/rafmatrix-neon"
 echo 'PASS_SCOPED both guest fixtures under QEMU user mode; physical device NOT_RUN'
else
 echo 'QEMU_USER_NOT_AVAILABLE; ARM64 execution NOT_RUN'
fi
