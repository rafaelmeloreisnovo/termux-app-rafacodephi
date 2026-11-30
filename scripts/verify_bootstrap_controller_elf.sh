#!/bin/sh
# ELF inspection: a platform interpreter is not a libc dependency or a runtime test.
set -eu
export LC_ALL=C
[ "$#" -eq 3 ] || exit 64
readelf=$1 nm=$2 bin=$3
for abi in aarch64 arm; do
    f="$bin/$abi/raf-bootstrap-ninja"
    case "$abi" in
        aarch64) machine=AArch64; class=ELF64; interp=/system/bin/linker64;;
        arm) machine=ARM; class=ELF32; interp=/system/bin/linker;;
    esac
    header=$("$readelf" -hW "$f")
    printf '%s\n' "$header" | grep -Eq "Class:[[:space:]]+$class[[:space:]]*$"
    printf '%s\n' "$header" | grep -Eq "Machine:[[:space:]]+$machine[[:space:]]*$"
    printf '%s\n' "$header" | grep -Eq 'Type:[[:space:]]+(DYN|EXEC)[[:space:]]'
    program=$("$readelf" -lW "$f")
    dynamic=$("$readelf" -dW "$f")
    if printf '%s\n' "$program" | grep -q 'INTERP'; then
        printf '%s\n' "$program" | grep -Fq "[Requesting program interpreter: $interp]" || {
            echo "unexpected interpreter: $f" >&2; exit 1; }
        printf '%s\n' "$abi PLATFORM_INTERPRETER=$interp"
    else
        # The existing _start has no dynamic relocation loader.
        if printf '%s\n' "$dynamic" | grep -Eq '\((REL|RELA|RELR|JMPREL|ANDROID_REL|ANDROID_RELA|ANDROID_RELR)\)'; then
            echo "dynamic relocations without interpreter: $f" >&2; exit 1
        fi
        printf '%s\n' "$abi PLATFORM_INTERPRETER=none"
    fi
    if printf '%s\n' "$dynamic" | grep -q '(NEEDED)'; then echo "unexpected dependency: $f" >&2; exit 1; fi
    undef=$("$nm" -u "$f")
    [ -z "$undef" ] || { echo "undefined symbols: $f" >&2; exit 1; }
done
echo 'FREESTANDING_DUAL_ARM_ELF=PASS_SCOPED'
