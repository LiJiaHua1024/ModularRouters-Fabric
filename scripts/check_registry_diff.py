#!/usr/bin/env python3
"""Compare the upstream NeoForge jar/resource surface with the Fabric jar."""
import json
import re
import sys
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
UPSTREAM = ROOT / "verification/upstream/modular-routers-13.2.7+mc1.21.1.jar"
MANIFEST = ROOT / "UPSTREAM_MANIFEST.json"
REPORT = ROOT / "verification/registry_diff.json"


def jar_data(path):
    with zipfile.ZipFile(path) as zf:
        return {name: zf.read(name) for name in zf.namelist() if not name.endswith("/")}


def read_texts(zf, names):
    out = {}
    for name in names:
        if name.endswith("/"):
            continue
        try:
            out[name] = zf.read(name).decode("utf-8", errors="replace")
        except KeyError:
            pass
    return out


def main():
    fabric_jars = sorted((ROOT / "build/libs").glob("*.jar"))
    fabric_jars = [p for p in fabric_jars if not p.name.endswith("-sources.jar")]
    if len(fabric_jars) != 1:
        print(f"expected exactly one non-sources Fabric jar, got {len(fabric_jars)}", file=sys.stderr)
        return 2
    if not UPSTREAM.exists():
        print(f"missing upstream reference jar: {UPSTREAM}", file=sys.stderr)
        return 2

    fabric = fabric_jars[0]
    up_entries = jar_data(UPSTREAM)
    fa_entries = jar_data(fabric)
    up_names = set(up_entries)
    fa_names = set(fa_entries)

    prefixes = ("data/modularrouters/", "assets/modularrouters/")
    up_files = {n for n in up_names if n.startswith(prefixes) and not n.endswith("/")}
    fa_files = {n for n in fa_names if n.startswith(prefixes) and not n.endswith("/")}
    missing_assets = sorted(up_files - fa_files)
    extra_assets = sorted(fa_files - up_files)

    fa_data_names = sorted(n for n in fa_names if n.startswith("data/") and n.endswith(".json"))
    fa_data = {name: fa_entries[name].decode("utf-8", errors="replace") for name in fa_data_names}
    combined_data = "\n".join(fa_data.values())
    neoforge_refs = sorted(n for n, text in fa_data.items() if "neoforge:" in text)
    # Old forge tags are unacceptable. Plain words in comments/descriptions are not data refs, so scan tokens.
    forge_refs = sorted(n for n, text in fa_data.items() if re.search(r'["#]forge:', text))

    manifest = json.loads(MANIFEST.read_text())
    source = "\n".join(p.read_text(errors="replace") for p in (ROOT / "src/main/java/me/desht/modularrouters/core").glob("*.java"))
    registry_missing = {}
    registry_missing_count = 0
    for key, ids in manifest["registries"].items():
        missing = [registry_id for registry_id in ids if f'"{registry_id}"' not in source]
        registry_missing[key] = missing
        registry_missing_count += len(missing)

    # Byte-level differences are expected where Forge/NeoForge condition or tag namespaces were migrated.
    # Record them for audit, but only missing paths and unmigrated references are hard failures.
    changed = []
    for name in sorted(up_files & fa_files):
        if up_entries[name] != fa_entries[name]:
            changed.append(name)

    report = {
        "upstream_jar": str(UPSTREAM),
        "fabric_jar": str(fabric),
        "asset_data_file_counts": {"upstream": len(up_files), "fabric": len(fa_files)},
        "missing_asset_or_data_files": missing_assets,
        "extra_asset_or_data_files": extra_assets,
        "registry_missing": registry_missing,
        "registry_missing_count": registry_missing_count,
        "neoforge_reference_files": neoforge_refs,
        "legacy_forge_reference_files": forge_refs,
        "changed_file_count": len(changed),
        "changed_files": changed,
    }
    REPORT.parent.mkdir(parents=True, exist_ok=True)
    REPORT.write_text(json.dumps(report, indent=2) + "\n")

    ok = not missing_assets and registry_missing_count == 0 and not neoforge_refs and not forge_refs
    print(f"Diff missing registry ids: {registry_missing_count}")
    print(f"Diff missing asset/data files: {len(missing_assets)}")
    print(f"NeoForge condition refs: {len(neoforge_refs)}")
    print(f"Legacy forge tag refs: {len(forge_refs)}")
    print(f"Changed files (audit only): {len(changed)}")
    return 0 if ok else 1


if __name__ == "__main__":
    raise SystemExit(main())
