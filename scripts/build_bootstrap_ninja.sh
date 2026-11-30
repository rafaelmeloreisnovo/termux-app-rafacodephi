#!/bin/sh
# Host build adapter for the existing freestanding controller, not bin/ninja.
# Arguments are supplied by Makefile.freestanding (canonical sources/flags).
set -eu
export LC_ALL=C
[ "$#" -ge 12 ] || { echo 'usage: make -f Makefile.freestanding bootstrap-ninja' >&2; exit 64; }
ninja=$1 jobs=$2 cc=$3 readelf=$4 nm=$5 cflags=$6 ldflags=$7 a64=$8 arm=$9
shift 9
build=$1 bin=$2
shift 2
case "$jobs" in ''|0*|*[!0-9]*) echo 'invalid NINJA_JOBS' >&2; exit 64;; esac
# Restrict Ninja manifest tokens to a safe literal alphabet; no eval or expansion.
valid() {
    case "$1" in ''|*[!a-zA-Z0-9_./=,+:\ -]*) echo 'unsupported build token' >&2; exit 64;; esac
}
for value in "$cc" "$cflags" "$ldflags" "$a64" "$arm" "$build" "$bin" "$@"; do valid "$value"; done
case "$cc$build$bin$a64$arm" in *' '*) echo 'spaces in compiler, directories or targets unsupported' >&2; exit 64;; esac
for tool in "$ninja" "$cc" "$readelf" "$nm" cmp mktemp; do
    command -v "$tool" >/dev/null 2>&1 || { echo "missing build tool: $tool" >&2; exit 69; }
done
mkdir -p "$build"
manifest="$build/build.ninja"
tmp=$(mktemp "$build/.manifest.XXXXXX")
trap 'rm -f "$tmp"' EXIT HUP INT TERM
{
    printf 'ninja_required_version = 1.3\nbuilddir = %s\ncc = %s\ncflags = %s\nldflags = %s\n' "$build" "$cc" "$cflags" "$ldflags"
    printf '%s\n' 'rule compile' '  command = $cc -target $target $abi_flags $cflags -MMD -MF $out.d -c $in -o $out' '  depfile = $out.d' '  deps = gcc' 'rule link' '  command = $cc -target $target $abi_flags $ldflags $in -o $out'
    for abi in aarch64 arm; do
        case "$abi" in aarch64) target=$a64; flags=;; arm) target=$arm; flags='-march=armv7-a -mfloat-abi=softfp';; esac
        objs=
        for src do
            case "$src" in src/bootstrap/*.c|src/bootstrap/*.S) ;; *) echo "unsupported source: $src" >&2; exit 64;; esac
            [ -f "$src" ] || { echo "missing source: $src" >&2; exit 66; }
            obj="$build/$abi/${src#src/}.o"
            printf 'build %s: compile %s\n  target = %s\n  abi_flags = %s\n' "$obj" "$src" "$target" "$flags"
            objs="$objs $obj"
        done
        printf 'build %s/%s/raf-bootstrap-ninja: link%s\n  target = %s\n  abi_flags = %s\n' "$bin" "$abi" "$objs" "$target" "$flags"
    done
    printf 'default %s/aarch64/raf-bootstrap-ninja %s/arm/raf-bootstrap-ninja\n' "$bin" "$bin"
} > "$tmp"
if [ ! -f "$manifest" ] || ! cmp -s "$tmp" "$manifest"; then mv "$tmp" "$manifest"; fi
"$ninja" -f "$manifest" -j "$jobs"
sh scripts/verify_bootstrap_controller_elf.sh "$readelf" "$nm" "$bin"
