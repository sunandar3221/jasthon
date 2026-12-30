#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
mkdir -p "$ROOT/build/classes"
find "$ROOT/src/main/java" -name '*.java' > "$ROOT/build/sources.txt"
javac --release 21 -encoding UTF-8 -d "$ROOT/build/classes" @"$ROOT/build/sources.txt"
jar cfe "$ROOT/build/jasthon.jar" dev.jasthon.Main -C "$ROOT/build/classes" .
echo "Build selesai: $ROOT/build/jasthon.jar"
