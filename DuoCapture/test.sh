#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
jdk="${JAVA_HOME:+$JAVA_HOME/bin/}"
mkdir -p out/tests
"${jdk}javac" -d out/tests src/dev/misang/duocapture/ShortcutMatcher.java src/dev/misang/duocapture/ShortcutRouter.java tests/*.java
"${jdk}java" -cp out/tests dev.misang.duocapture.ShortcutMatcherTest
"${jdk}java" -cp out/tests dev.misang.duocapture.ShortcutRouterTest
