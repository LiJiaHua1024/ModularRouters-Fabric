#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
mkdir -p verification/logs
scripts/prepare_run_dir.sh
# Bare server/client smoke is intentionally isolated from ecosystem mods left by other verification runs.
rm -rf run/mods
rm -f run/config/lithium.properties
log=verification/logs/server_smoke.log
fifo=$(mktemp -u /tmp/mr-server-stdin.XXXXXX)
mkfifo "$fifo"
cleanup() {
  exec 3>&- 2>/dev/null || true
  rm -f "$fifo"
}
trap cleanup EXIT
# fd 3 keeps the FIFO writer open so the server can start before /stop is sent.
exec 3<>"$fifo"
: >"$log"
JAVA_HOME="${JAVA_HOME:-/usr/lib/jvm/java-17-openjdk-amd64}" ./gradlew runServer --no-daemon <"$fifo" >"$log" 2>&1 &
gradlew_pid=$!
ready=0
for _ in $(seq 1 90); do
  if grep -q 'Done (' "$log" 2>/dev/null; then ready=1; break; fi
  if ! kill -0 "$gradlew_pid" 2>/dev/null; then break; fi
  sleep 1
done
if [[ $ready != 1 ]]; then
  echo 'server did not reach Done' >&2
  tail -80 "$log" >&2 || true
  kill "$gradlew_pid" 2>/dev/null || true
  exit 1
fi
printf 'stop\n' >&3
set +e
wait "$gradlew_pid"
rc=$?
set -e
cat "$log" | tail -40
python3 scripts/check_log_clean.py "$log"
grep -q 'Done (' "$log"
grep -q 'Stopping the server' "$log"
grep -q 'All dimensions are saved' "$log"
if [[ $rc -ne 0 ]]; then
  echo "server smoke exit rc=$rc" >&2
  exit "$rc"
fi
echo 'server smoke: PASS'
