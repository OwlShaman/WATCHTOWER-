#!/bin/bash
set -eu
cd "$(dirname "$0")/.."
build=$(mktemp -d); trap 'rm -rf "$build"' EXIT
javac -d "$build" app/src/main/java/org/watchtower/alert/Rules.java tests/RulesTest.java app/src/main/java/org/watchtower/alert/Atmosphere.java tests/AtmosphereTest.java
java -cp "$build" org.watchtower.alert.RulesTest

java -cp "$build" org.watchtower.alert.AtmosphereTest
