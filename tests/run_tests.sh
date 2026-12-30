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

echo "=== 3. Beginner-Friendly Syntax & Mandatory \${} ==="
$JASTHON "$ROOT/tests/test_beginner_syntax.jsn"

echo "=== 4. Negative Tests: Bare \$var MUST fail ==="
if $JASTHON -e 'nama = "Budi"; print $nama' >/dev/null 2>"$TMP/err1.txt"; then
    echo "FAIL: bare \$nama seharusnya ditolak!"
    exit 1
fi
grep -q "tidak diperbolehkan" "$TMP/err1.txt"
echo "PASS: bare \$nama ditolak dengan pesan jelas"

if $JASTHON -e 'nama = "Budi"; print "Halo $nama"' >/dev/null 2>"$TMP/err2.txt"; then
    echo "FAIL: interpolasi \$nama tanpa {} seharusnya ditolak!"
    exit 1
fi
grep -q 'Wajib pakai' "$TMP/err2.txt"
echo "PASS: interpolasi \"Halo \$nama\" tanpa {} ditolak dengan pesan jelas"

echo "=== 5. Java JVM Interop ==="
$JASTHON "$ROOT/tests/test_java_interop.jsn"

echo "=== 6. Popular Java Standard Libraries ==="
$JASTHON "$ROOT/tests/test_popular_java_libs.jsn"

echo "=== 6b. Aliases (use/import/from..import as) & Resilience ==="
$JASTHON "$ROOT/tests/test_aliases_and_resilience.jsn"

echo "=== 7. Examples ==="
$JASTHON "$ROOT/examples/hello.jsn"
$JASTHON "$ROOT/examples/java_interop.jsn"
$JASTHON "$ROOT/examples/oop_and_try.jsn"
$JASTHON "$ROOT/examples/shared.fsn"

echo "=== 8. Bidirectional Converter: Jasthon -> Fasthon -> Run ==="
$JASTHON convert "$ROOT/examples/hello.jsn" --to fasthon -o "$TMP/hello.fsn"
$JASTHON check "$TMP/hello.fsn"
$JASTHON "$TMP/hello.fsn"

$JASTHON convert "$ROOT/tests/test_beginner_syntax.jsn" --to fasthon -o "$TMP/beginner.fsn"
$JASTHON check "$TMP/beginner.fsn"

$JASTHON convert "$ROOT/examples/oop_and_try.jsn" --to fasthon -o "$TMP/oop.fsn"
$JASTHON check "$TMP/oop.fsn"

echo "=== 9. Bidirectional Converter: Fasthon -> Jasthon -> Run ==="
$JASTHON convert "$ROOT/examples/shared.fsn" --to jasthon -o "$TMP/shared.jsn"
$JASTHON check "$TMP/shared.jsn"
$JASTHON "$TMP/shared.jsn"

echo "=== 10. Round-trip: Fasthon -> Jasthon -> Fasthon ==="
$JASTHON convert "$TMP/shared.jsn" --to fasthon -o "$TMP/shared_rt.fsn"
$JASTHON check "$TMP/shared_rt.fsn"
$JASTHON "$TMP/shared_rt.fsn"

echo "=== 11. Bidirectional Converter: Java -> Jasthon -> Run ==="
$JASTHON convert "$ROOT/examples/SampleJava.java" --to jasthon -o "$TMP/sample.jsn"
$JASTHON check "$TMP/sample.jsn"
$JASTHON "$TMP/sample.jsn"

echo "=== 12. Bidirectional Converter: Jasthon -> Java -> javac -> Run ==="
$JASTHON convert "$ROOT/examples/java_interop.jsn" --to java -o "$TMP/JavaInteropDemo.java"
javac "$TMP/JavaInteropDemo.java"
java -cp "$TMP" JavaInteropDemo

echo "=== 13. Original FasthonJIT Tests (if present) ==="
if [ -d "/home/antigravity/fasthonjit/tests" ]; then
    for f in test_all_features.fsn test_v2_features.fsn test_bugs_and_syntax.fsn test_user_case.fsn test_single_line_fn.fsn; do
        echo "  -> Running fasthonjit/tests/$f"
        $JASTHON "/home/antigravity/fasthonjit/tests/$f"
    done
fi

echo "=== SEMUA TEST JASTHON LULUS 100%! ==="
