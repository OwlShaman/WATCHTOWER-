#!/bin/bash
set -eu
cd "$(dirname "$0")/.."
build=$(mktemp -d); trap 'rm -rf "$build"' EXIT
javac -d "$build" app/src/main/java/org/watchtower/alert/Rules.java tests/RulesTest.java app/src/main/java/org/watchtower/alert/Atmosphere.java tests/AtmosphereTest.java app/src/main/java/org/watchtower/alert/CourseMath.java tests/CourseMathTest.java app/src/main/java/org/watchtower/alert/SosMessage.java tests/SosMessageTest.java
javac -d "$build" app/src/main/java/org/watchtower/alert/{DispatchLog,ScannerAudio}.java tests/{DispatchLog,ScannerAudio}Test.java
java -cp "$build" org.watchtower.alert.ScannerAudioTest
java -cp "$build" org.watchtower.alert.DispatchLogTest
java -cp "$build" org.watchtower.alert.RulesTest

java -cp "$build" org.watchtower.alert.AtmosphereTest

java -cp "$build" org.watchtower.alert.CourseMathTest

java -cp "$build" org.watchtower.alert.SosMessageTest

javac -d "$build" app/src/main/java/org/watchtower/alert/SafetySignals.java tests/SafetySignalsTest.java
java -cp "$build" org.watchtower.alert.SafetySignalsTest

javac -d "$build" app/src/main/java/org/watchtower/alert/FlowMath.java tests/FlowMathTest.java
java -cp "$build" org.watchtower.alert.FlowMathTest

node tests/reserve.cjs
python3 tests/survival_scenarios.py
node tests/strix_stress.cjs
node tests/phase3.cjs
node tests/fall.cjs
node tests/household.cjs
node tests/emergency.cjs
node tests/family_dialogues.cjs
node tests/phase2/replay.cjs
node tests/evolving.cjs
python3 tests/resources.py
python3 tests/strix_multimodal.py --self-test
python3 tools/strix_advanced_package.py self-test
javac -d "$build" app/src/main/java/org/watchtower/alert/StrixPackage.java tests/StrixPackageTest.java
java -cp "$build" org.watchtower.alert.StrixPackageTest
python3 tools/strix_training.py --self-test
python3 tests/release_gate.py --self-test

python3 audit/field/test_trial.py
node tests/medical_sources.cjs

