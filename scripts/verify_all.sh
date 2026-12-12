#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
export JAVA_HOME=/usr/lib/jvm/java-25-openjdk-amd64
mkdir -p verification/logs verification/screenshots

step() { printf '\n===== %s =====\n' "$*"; }

step '1/5 build with strict Mixin run configuration'
grep -q -- '-Dmixin.debug.verify=true' build.gradle
grep -q -- '-Dmixin.debug.strict=true' build.gradle
./gradlew build --no-daemon 2>&1 | tee verification/logs/build.log

step '2/5 upstream/Fabric jar registry and asset diff'
scripts/ensure_upstream_reference.sh
python3 scripts/check_registry_diff.py 2>&1 | tee verification/logs/registry_diff.log
grep -q 'Diff missing registry ids: 0' verification/logs/registry_diff.log
grep -q 'Diff missing asset/data files: 0' verification/logs/registry_diff.log
grep -q 'NeoForge condition refs: 0' verification/logs/registry_diff.log
grep -q 'Legacy forge tag refs: 0' verification/logs/registry_diff.log

step '3/5 Fabric GameTest'
./gradlew runGametest --no-daemon 2>&1 | tee verification/logs/gametest.log
grep -q 'required tests passed' verification/logs/gametest.log

step '4/5 dedicated server and multiplayer client smoke'
scripts/run_server_smoke.sh 2>&1 | tee verification/logs/server_smoke_wrapper.log
scripts/run_client_server_smoke.sh 2>&1 | tee verification/logs/client_server_wrapper.log
grep -q 'client automation status: OK' verification/logs/client_server_wrapper.log

step '5/5 Fabric ecosystem startup smoke'
scripts/run_ecosystem_smoke.sh 2>&1 | tee verification/logs/ecosystem_wrapper.log
grep -q 'ecosystem smoke: PASS' verification/logs/ecosystem_wrapper.log

step 'verification summary'
printf 'build: PASS\n'
grep -E 'Diff missing registry ids|Diff missing asset/data files|NeoForge condition refs|Legacy forge tag refs' verification/logs/registry_diff.log
grep -E 'GAME TESTS COMPLETE|required tests passed' verification/logs/gametest.log | tail -2
printf 'server smoke: PASS\nclient/server smoke: PASS\necosystem smoke: PASS\n'
printf 'verify_all: PASS\n'
