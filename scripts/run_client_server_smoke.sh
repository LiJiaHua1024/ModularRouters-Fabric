#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
mkdir -p verification/logs verification/screenshots
scripts/prepare_run_dir.sh
# Bare server/client smoke is intentionally isolated from ecosystem mods left by other verification runs.
rm -rf run/mods
rm -f run/config/lithium.properties
server_log=verification/logs/server_network.log
client_log=verification/logs/client_network.log
fifo=$(mktemp -u /tmp/mr-netserver-stdin.XXXXXX)
mkfifo "$fifo"
server_pid=''
cleanup() {
  if [[ -n "$server_pid" ]] && kill -0 "$server_pid" 2>/dev/null; then
    printf 'stop\n' >&3 2>/dev/null || true
    for _ in $(seq 1 20); do kill -0 "$server_pid" 2>/dev/null || break; sleep 1; done
    kill "$server_pid" 2>/dev/null || true
  fi
  exec 3>&- 2>/dev/null || true
  rm -f "$fifo"
}
trap cleanup EXIT
exec 3<>"$fifo"
rm -rf verification/screenshots verification/client_automation_status.txt
mkdir -p verification/screenshots
: >"$server_log"
JAVA_HOME=/usr/lib/jvm/java-25-openjdk-amd64 ./gradlew runServerVerify --no-daemon <"$fifo" >"$server_log" 2>&1 &
server_pid=$!
ready=0
for _ in $(seq 1 90); do
  grep -q 'Done (' "$server_log" 2>/dev/null && { ready=1; break; }
  kill -0 "$server_pid" 2>/dev/null || break
  sleep 1
done
[[ $ready == 1 ]] || { echo 'verification server did not reach Done' >&2; tail -80 "$server_log" >&2; exit 1; }
set +e
JAVA_HOME=/usr/lib/jvm/java-25-openjdk-amd64 timeout 360 xvfb-run -a ./gradlew runClientVerify --no-daemon >"$client_log" 2>&1
client_rc=$?
set -e
status=$(cat verification/client_automation_status.txt 2>/dev/null || echo missing)
echo "client automation status: $status"
echo "client process rc=$client_rc"
python3 scripts/check_log_clean.py "$server_log"
python3 scripts/check_log_clean.py "$client_log"
[[ $status == OK ]]
count=$(find verification/screenshots -maxdepth 1 -type f -name '*.png' | wc -l)
echo "screenshots: $count"
[[ $count -ge 4 ]]
printf 'stop\n' >&3
set +e
wait "$server_pid"
server_rc=$?
set -e
server_pid=''
grep -q 'Stopping the server' "$server_log"
grep -q 'All dimensions are saved' "$server_log"
echo "server stop rc=$server_rc"
echo 'client/server smoke: PASS'
