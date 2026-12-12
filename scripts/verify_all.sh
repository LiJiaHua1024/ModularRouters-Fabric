#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
export JAVA_HOME=/usr/lib/jvm/java-25-openjdk-amd64
mkdir -p verification/logs verification/screenshots verification/review_screenshots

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

step '5/5 in-world full ecosystem multiplayer verification'
scripts/run_inworld_ecosystem.sh 2>&1 | tee verification/logs/inworld_ecosystem_wrapper.log
grep -q 'in-world ecosystem verification: PASS' verification/logs/inworld_ecosystem_wrapper.log
python3 scripts/check_review_regressions.py 2>&1 | tee verification/logs/review_static_regressions.log
python3 scripts/check_release_compliance.py 2>&1 | tee verification/logs/release_compliance.log

step 'verification summary'
printf 'build: PASS\n'
grep -E 'Diff missing registry ids|Diff missing asset/data files|NeoForge condition refs|Legacy forge tag refs' verification/logs/registry_diff.log
grep -E 'GAME TESTS COMPLETE|required tests passed' verification/logs/gametest.log | tail -2
printf 'server smoke: PASS\nclient/server smoke: PASS\nin-world ecosystem verification: PASS\n'
grep 'review static regressions: PASS' verification/logs/review_static_regressions.log
grep 'release compliance: PASS' verification/logs/release_compliance.log
printf 'verify_all: PASS\n'
