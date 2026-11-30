#!/bin/sh
# Synthetic cross-compile fixture: never a physical Android/controller test.
set -eu
export LC_ALL=C
root=$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)
d=$(mktemp -d)
trap 'rm -rf "$d"' EXIT
mkdir -p "$d/scripts" "$d/src/bootstrap"
cp "$root/scripts/build_bootstrap_ninja.sh" "$root/scripts/verify_bootstrap_controller_elf.sh" "$d/scripts/"
printf '#define RESULT 17\n' > "$d/src/bootstrap/fixture.h"
cat > "$d/src/bootstrap/fixture.c" <<'C'
#include "fixture.h"
int result(void) {return RESULT;}
C
cat > "$d/src/bootstrap/start.S" <<'ASM'
.text
.global _start
_start:
 bl result
#if defined(__aarch64__)
 mov x8,#93
 svc #0
#else
 mov r7,#1
 svc #0
#endif
ASM
run() {
    make -C "$d" -f "$root/Makefile.freestanding" CC=clang READELF=readelf NM=nm \
        BOOTSTRAP_C=src/bootstrap/fixture.c BOOTSTRAP_S=src/bootstrap/start.S "$@" bootstrap-ninja
}
run > "$d/first.log"
grep -q 'FREESTANDING_DUAL_ARM_ELF=PASS_SCOPED' "$d/first.log"
run > "$d/second.log"
grep -q 'no work to do' "$d/second.log"
printf '#define RESULT 19\n' > "$d/src/bootstrap/fixture.h"
run > "$d/third.log"
grep -q 'aarch64/bootstrap/fixture.c.o' "$d/third.log"
grep -q 'arm/bootstrap/fixture.c.o' "$d/third.log"
bin="$d/bin/freestanding-ninja"
cp "$bin/arm/raf-bootstrap-ninja" "$d/arm.saved"
cp "$bin/aarch64/raf-bootstrap-ninja" "$bin/arm/raf-bootstrap-ninja"
if sh "$d/scripts/verify_bootstrap_controller_elf.sh" readelf nm "$bin"; then exit 1; fi
mv "$d/arm.saved" "$bin/arm/raf-bootstrap-ninja"
if sh "$d/scripts/verify_bootstrap_controller_elf.sh" readelf false "$bin"; then exit 1; fi
if run NINJA_JOBS=00 > "$d/bad-jobs.log" 2>&1; then exit 1; fi
grep -q 'invalid NINJA_JOBS' "$d/bad-jobs.log"
echo 'BOOTSTRAP_NINJA_FIXTURE=PASS_SCOPED'
