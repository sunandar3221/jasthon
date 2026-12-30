#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
JASTHON="java -jar $ROOT/build/jasthon.jar"
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT

echo "=== 1. Version & Help ==="
$JASTHON --version

echo "=== 2. Jasthon New Features ==="
$JASTHON "$ROOT/tests/test_jasthon_features.jsn"

echo "=== 3. Java JVM Interop ==="
$JASTHON "$ROOT/tests/test_java_interop.jsn"

echo "=== 4. Examples ==="
$JASTHON "$ROOT/examples/hello.jsn"
$JASTHON "$ROOT/examples/java_interop.jsn"
$JASTHON "$ROOT/examples/oop_and_try.jsn"
$JASTHON "$ROOT/examples/shared.fsn"

echo "=== 5. Bidirectional Converter: Jasthon -> Fasthon -> Run ==="
$JASTHON convert "$ROOT/examples/hello.jsn" --to fasthon -o "$TMP/hello.fsn"
$JASTHON check "$TMP/hello.fsn"
$JASTHON "$TMP/hello.fsn"

$JASTHON convert "$ROOT/examples/oop_and_try.jsn" --to fasthon -o "$TMP/oop.fsn"
$JASTHON check "$TMP/oop.fsn"

echo "=== 6. Bidirectional Converter: Fasthon -> Jasthon -> Run ==="
$JASTHON convert "$ROOT/examples/shared.fsn" --to jasthon -o "$TMP/shared.jsn"
$JASTHON check "$TMP/shared.jsn"
$JASTHON "$TMP/shared.jsn"

echo "=== 7. Round-trip: Fasthon -> Jasthon -> Fasthon ==="
$JASTHON convert "$TMP/shared.jsn" --to fasthon -o "$TMP/shared_rt.fsn"
$JASTHON check "$TMP/shared_rt.fsn"
$JASTHON "$TMP/shared_rt.fsn"

echo "=== 8. Original FasthonJIT Tests (if present) ==="
if [ -d "/home/antigravity/fasthonjit/tests" ]; then
    for f in test_all_features.fsn test_v2_features.fsn test_bugs_and_syntax.fsn test_user_case.fsn test_single_line_fn.fsn; do
        echo "  -> Running fasthonjit/tests/$f"
        $JASTHON "/home/antigravity/fasthonjit/tests/$f"
    done
fi

echo "=== SEMUA TEST JASTHON LULUS 100%! ==="
