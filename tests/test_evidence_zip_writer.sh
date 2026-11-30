#!/bin/sh
set -eu
root=$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)
out=$(mktemp -d)
trap 'rm -rf "$out"' EXIT
javac --release 8 -d "$out" "$root/app/src/main/java/com/termux/app/orchestration/EvidenceZipWriter.java" "$root/tests/EvidenceZipWriterTest.java"
java -cp "$out" com.termux.app.orchestration.EvidenceZipWriterTest
