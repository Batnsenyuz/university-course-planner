#!/usr/bin/env sh
set -eu
cd "$(dirname "$0")/.."
: "${ALGS4_JAR:=lib/algs4.jar}"
: "${JAVA_HOME:=}"
classpath="$ALGS4_JAR:build/classes"
if [ "$#" -gt 1 ]; then
    echo "Usage: sh tools/run.sh [test|demo]" >&2
    exit 1
fi
case "${1:-demo}" in
    demo|test) ;;
    *) echo "Usage: sh tools/run.sh [test|demo]" >&2; exit 1 ;;
esac
if [ ! -f "$ALGS4_JAR" ]; then
    echo "Set ALGS4_JAR or place algs4.jar at lib/algs4.jar." >&2
    exit 1
fi
mkdir -p build/classes
"${JAVA_HOME:+$JAVA_HOME/bin/}javac" -encoding UTF-8 -cp "$ALGS4_JAR" -d build/classes src/planner/*.java
if [ "${1:-demo}" = test ]; then
    "${JAVA_HOME:+$JAVA_HOME/bin/}javac" -encoding UTF-8 -cp "$classpath" -d build/classes tests/planner/*.java
    "${JAVA_HOME:+$JAVA_HOME/bin/}java" -cp "$classpath" planner.PlannerChecks
else
    "${JAVA_HOME:+$JAVA_HOME/bin/}java" -cp "$classpath" planner.Main data
fi
