#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
mkdir -p verification/logs verification/ecosystem-mods verification/review_screenshots
scripts/prepare_run_dir.sh
python3 - <<'PY'
import os, urllib.request
mods = {
    'sodium-fabric-0.8.15+mc1.21.1.jar': 'https://cdn.modrinth.com/data/AANobbMI/versions/P6SEPTir/sodium-fabric-0.8.15%2Bmc1.21.1.jar',
    'lithium-fabric-0.15.4+mc1.21.1.jar': 'https://cdn.modrinth.com/data/gvQqBUqZ/versions/N08Z8wog/lithium-fabric-0.15.4%2Bmc1.21.1.jar',
    'emi-1.1.24+1.21.1+fabric.jar': 'https://cdn.modrinth.com/data/fRiHVvU7/versions/on5GT1qh/emi-1.1.24%2B1.21.1%2Bfabric.jar',
    'Jade-1.21.1-Fabric-15.11.1.jar': 'https://cdn.modrinth.com/data/nvQzSEkH/versions/UyQM9mfd/Jade-1.21.1-Fabric-15.11.1.jar',
    'modmenu-11.0.5.jar': 'https://cdn.modrinth.com/data/mOgUt4GM/versions/6lgOkclV/modmenu-11.0.5.jar',
    'Patchouli-1.21.1-93-FABRIC.jar': 'https://cdn.modrinth.com/data/nU0bVIaL/versions/XIjNwQkI/Patchouli-1.21.1-93-FABRIC.jar',
}
os.makedirs('verification/ecosystem-mods', exist_ok=True)
for name, url in mods.items():
    path = os.path.join('verification/ecosystem-mods', name)
    if not os.path.exists(path) or os.path.getsize(path) < 10000:
        urllib.request.urlretrieve(url, path)
    print(f'{name}: {os.path.getsize(path)} bytes')
PY
rm -rf run/mods run/world verification/review_screenshots verification/screenshots
mkdir -p run/mods verification/screenshots verification/review_screenshots
rm -f verification/jade_router_tooltip.txt
cp verification/ecosystem-mods/*.jar run/mods/
rm -f run/config/lithium.properties verification/client_automation_status.txt verification/server_assertions_status.txt

server_log=verification/logs/inworld_server.log
client_log=verification/logs/inworld_client.log
fifo=$(mktemp -u /tmp/mr-inworld-server-stdin.XXXXXX)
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
: >"$server_log"
JAVA_HOME=/usr/lib/jvm/java-25-openjdk-amd64 ./gradlew runServerWorldVerify --no-daemon <"$fifo" >"$server_log" 2>&1 &
server_pid=$!
ready=0
for _ in $(seq 1 120); do
  grep -q 'Done (' "$server_log" 2>/dev/null && { ready=1; break; }
  kill -0 "$server_pid" 2>/dev/null || break
  sleep 1
done
[[ $ready == 1 ]] || { echo 'in-world verification server did not reach Done' >&2; tail -100 "$server_log" >&2; exit 1; }

set +e
if [[ -z "${MR_FORCE_XVFB:-}" ]] && nvidia-smi >/dev/null 2>&1 && DISPLAY=:0 xset q >/dev/null 2>&1; then
  # Xvfb itself is a software framebuffer and cannot use the Tesla T4.  This machine
  # already runs an NVIDIA-backed Xorg server, so use that display for the GPU-accelerated
  # client; set MR_FORCE_XVFB=1 to diagnose the pure-Xvfb llvmpipe path instead.
  echo 'client display: NVIDIA Xorg :0 (Tesla T4 accelerated)'
  DISPLAY=:0 JAVA_HOME=/usr/lib/jvm/java-25-openjdk-amd64 timeout 540 ./gradlew runClientWorldVerify --no-daemon >"$client_log" 2>&1
else
  echo 'client display: xvfb-run software framebuffer'
  JAVA_HOME=/usr/lib/jvm/java-25-openjdk-amd64 timeout 540 xvfb-run -a ./gradlew runClientWorldVerify --no-daemon >"$client_log" 2>&1
fi
client_rc=$?
set -e
client_status=$(cat verification/client_automation_status.txt 2>/dev/null || echo missing)
echo "client automation status: $client_status"
echo "client process rc=$client_rc"

server_ready=0
for _ in $(seq 1 40); do
  [[ -f verification/server_assertions_status.txt ]] && { server_ready=1; break; }
  sleep 1
done
server_status=$(cat verification/server_assertions_status.txt 2>/dev/null || echo missing)
echo "server synchronization assertions: $server_status"

printf 'stop\n' >&3
set +e
wait "$server_pid"
server_rc=$?
set -e
server_pid=''

mv verification/screenshots/*.png verification/review_screenshots/ 2>/dev/null || true
shot_count=$(find verification/review_screenshots -maxdepth 1 -type f -name '*.png' | wc -l)
echo "review screenshots: $shot_count"
find verification/review_screenshots -maxdepth 1 -type f -name '*.png' -printf '%f\n' | sort

for mod in sodium lithium emi jade modmenu patchouli modularrouters; do
  grep -q -- "- $mod " "$client_log" || { echo "mod $mod not listed as loaded on client" >&2; exit 1; }
done
grep -q '\[MR_VERIFY\] patchouliGuideBookRecipeCraft: PASS' "$server_log"
grep -q '\[MR_VERIFY\] patchouliGuideBookScreenOpen: PASS' "$client_log"
grep -q '\[MR_VERIFY\] emiModuleFilterGhostDrop: PASS' "$client_log"
grep -q '\[MR_VERIFY\] emiBulkFilterGhostDrop: PASS' "$client_log"
grep -q '\[MR_VERIFY\] emiGhostDropServerSync: PASS' "$server_log"
grep -q '\[MR_VERIFY\] server fixture ready' "$server_log"
grep -q '\[MR_VERIFY\] server GUI synchronization assertions passed' "$server_log"
if [[ -z "${MR_FORCE_XVFB:-}" ]]; then
  grep -q 'OpenGL Renderer: Tesla T4' "$client_log" || { echo 'client did not render on Tesla T4' >&2; exit 1; }
fi
grep -q 'Stopping the server' "$server_log"
grep -q 'All dimensions are saved' "$server_log"
python3 scripts/check_log_clean.py "$server_log"
python3 scripts/check_log_clean.py "$client_log"
[[ $client_status == OK ]]
[[ $server_status == OK ]]
[[ $client_rc -eq 0 ]]
[[ $shot_count -ge 10 ]]
echo "server stop rc=$server_rc"
echo 'in-world ecosystem verification: PASS'
