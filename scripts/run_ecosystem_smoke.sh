#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
mkdir -p verification/logs verification/ecosystem-mods
scripts/prepare_run_dir.sh
python3 - <<'PY'
import os, urllib.request
mods = {
    'sodium-fabric-0.8.15+mc1.21.1.jar': 'https://cdn.modrinth.com/data/AANobbMI/versions/P6SEPTir/sodium-fabric-0.8.15%2Bmc1.21.1.jar',
    'lithium-fabric-0.15.4+mc1.21.1.jar': 'https://cdn.modrinth.com/data/gvQqBUqZ/versions/N08Z8wog/lithium-fabric-0.15.4%2Bmc1.21.1.jar',
    'emi-1.1.24+1.21.1+fabric.jar': 'https://cdn.modrinth.com/data/fRiHVvU7/versions/on5GT1qh/emi-1.1.24%2B1.21.1%2Bfabric.jar',
    'Jade-1.21.1-Fabric-15.11.1.jar': 'https://cdn.modrinth.com/data/nvQzSEkH/versions/UyQM9mfd/Jade-1.21.1-Fabric-15.11.1.jar',
    'modmenu-11.0.5.jar': 'https://cdn.modrinth.com/data/mOgUt4GM/versions/6lgOkclV/modmenu-11.0.5.jar',
}
os.makedirs('verification/ecosystem-mods', exist_ok=True)
for name, url in mods.items():
    path = os.path.join('verification/ecosystem-mods', name)
    if not os.path.exists(path) or os.path.getsize(path) < 10000:
        urllib.request.urlretrieve(url, path)
    print(f'{name}: {os.path.getsize(path)} bytes')
PY
rm -rf run/mods
mkdir -p run/mods
cp verification/ecosystem-mods/*.jar run/mods/
mkdir -p run/config
# Lithium's chunk-access/inactive-navigation hooks generate synthetic-bridge
# conflicts under the strict Mixin audit in Loom's named-mapping development
# runtime. Keep strict mode enabled and disable only those optional hooks.
printf 'mixin.world.chunk_access=false\nmixin.entity.inactive_navigations=false\n' > run/config/lithium.properties
log=verification/logs/ecosystem_client.log
set +e
JAVA_HOME=/usr/lib/jvm/java-25-openjdk-amd64 timeout 180 xvfb-run -a ./gradlew runClientTitle --no-daemon >"$log" 2>&1
rc=$?
set -e
rm -rf run/mods
echo "ecosystem client rc=$rc"
grep -q '\[MR_VERIFY\] client title reached' "$log"
for mod in sodium lithium emi jade modmenu modularrouters; do
  grep -q -- "- $mod " "$log" || { echo "mod $mod not listed as loaded" >&2; exit 1; }
done
python3 scripts/check_log_clean.py "$log"
[[ $rc -eq 0 ]]
echo 'ecosystem smoke: PASS (Fabric API + Sodium + Lithium + EMI + Jade + Mod Menu)'
