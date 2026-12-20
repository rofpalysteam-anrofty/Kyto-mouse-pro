#!/bin/sh
# Tests of the mapping logic (no Android needed):  sh test/run.sh
set -e
cd "$(dirname "$0")/.."
OUT="${TMPDIR:-/tmp}/kyto-test-classes"
rm -rf "$OUT" && mkdir -p "$OUT"
javac -d "$OUT" app/src/main/java/org/kyto/mouse/core/*.java test/EngineTest.java test/ControlsTest.java test/LobbyTest.java
java -cp "$OUT" EngineTest
