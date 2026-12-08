#!/bin/sh
# SPDX-License-Identifier: GPL-3.0-only
# RAFCODEPHI — gate independente de SDK/NDK; licença COPYING.
set -eu
cd "$(dirname "$0")/.."
tmp="$(mktemp -d)"
trap 'rm -rf "$tmp"' EXIT HUP INT TERM
src=app/src/main/java/com/termux/app/rafmatrix
javac --release 8 -Xlint:all,-options -Werror -d "$tmp" "$src"/*.java tests/rafmatrix/RAFMatrixSelftest.java
java -cp "$tmp" RAFMatrixSelftest
for cls in RAFMatrixABI RAFMatrixWord RAFMatrixBounds RAFMatrixCRC RAFMatrixKernels RAFMatrixEngine; do
 javap -p -c -classpath "$tmp" "com.termux.app.rafmatrix.$cls" > "$tmp/$cls.bytecode"
 if grep -E '(^|[[:space:]])(native|new|newarray|anewarray|multianewarray|invokedynamic|invokeinterface|monitorenter|monitorexit)([[:space:]]|$)' "$tmp/$cls.bytecode"; then
  echo "FAIL forbidden allocation/native opcode: $cls"; exit 1
 fi
 if grep -E 'invoke(static|virtual|special)' "$tmp/$cls.bytecode" | grep -vE 'com/termux/app/rafmatrix/|java/lang/Object."<init>"'; then
  echo "FAIL external invocation: $cls"; exit 1
 fi
done
echo 'PASS_SCOPED bytecode gate; no APK/ART/ARM64 claim'
