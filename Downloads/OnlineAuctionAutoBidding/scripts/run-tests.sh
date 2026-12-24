#!/usr/bin/env bash
# يشغّل الاختبارات دون Ant أو مكتبات خارجية. المسارات النسبية تسمح بمسافات في اسم المجلد.
set -euo pipefail
cd "$(dirname "$0")/.."

if [ -n "${JAVA_HOME:-}" ] && [ -x "$JAVA_HOME/bin/javac" ]; then
    JAVAC="$JAVA_HOME/bin/javac"; JAVA="$JAVA_HOME/bin/java"
else
    JAVAC="$(command -v javac || true)"; JAVA="$(command -v java || true)"
fi
if [ -z "$JAVAC" ] || [ -z "$JAVA" ]; then
    echo "لم يتم العثور على java/javac. ثبّت JDK ثم أعد المحاولة." >&2
    exit 1
fi

OUT="build/script-tests"
rm -rf "$OUT" && mkdir -p "$OUT"
find src test -name '*.java' > "$OUT/sources.txt"
"$JAVAC" --release 11 -encoding UTF-8 -Xlint:all -d "$OUT" @"$OUT/sources.txt"
"$JAVA" -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 -cp "$OUT" com.auction.test.AuctionEngineTest
