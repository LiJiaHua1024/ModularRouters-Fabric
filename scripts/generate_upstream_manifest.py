#!/usr/bin/env python3
"""Generate a deterministic registry/resource manifest from upstream ModularRouters v13.2.7 sources."""
import hashlib
import json
import re
import sys
from pathlib import Path

ROOT = Path(sys.argv[1]).resolve() if len(sys.argv) > 1 else Path(__file__).resolve().parents[1]
OUT = Path(sys.argv[2]).resolve() if len(sys.argv) > 2 else ROOT / "UPSTREAM_MANIFEST.json"

REGISTRY_SCAN = {
    "items": "src/main/java/me/desht/modularrouters/core/ModItems.java",
    "blocks": "src/main/java/me/desht/modularrouters/core/ModBlocks.java",
    "block_entities": "src/main/java/me/desht/modularrouters/core/ModBlockEntities.java",
    "menus": "src/main/java/me/desht/modularrouters/core/ModMenuTypes.java",
    "recipes": "src/main/java/me/desht/modularrouters/core/ModRecipes.java",
    "sounds": "src/main/java/me/desht/modularrouters/core/ModSounds.java",
    "data_components": "src/main/java/me/desht/modularrouters/core/ModDataComponents.java",
    "creative_tabs": "src/main/java/me/desht/modularrouters/core/ModCreativeModeTabs.java",
}

REGISTER_RE = re.compile(r'\bregister(?:NoItem|WithItem|Menu|Simple|ComponentType)?\s*\(\s*"([a-z0-9_./]+)"')
SOUND_RE = re.compile(r'\bregister\s*\(\s*"([a-z0-9_./]+)"')
RESOURCE_RE = re.compile(r'"(modularrouters:[a-z0-9_./]+)"')


def rel_files(base):
    if not base.exists():
        return []
    return sorted(p for p in base.rglob("*") if p.is_file())


def file_entry(root, path):
    data = path.read_bytes()
    return {
        "path": str(path.relative_to(root)).replace('\\', '/'),
        "sha256": hashlib.sha256(data).hexdigest(),
        "bytes": len(data),
    }


def extract_registered(root, rel):
    path = root / rel
    if not path.exists():
        return []
    text = path.read_text()
    names = []
    for match in REGISTER_RE.finditer(text):
        name = match.group(1)
        if name not in names:
            names.append(name)
    # ModMenuTypes uses some helper/factory methods; capture explicit ResourceLocation-ish names too.
    for match in re.finditer(r'\b(?:register|registerMenu)\s*\(\s*"([a-z0-9_./]+)"', text):
        name = match.group(1)
        if name not in names:
            names.append(name)
    return sorted(names)


def resource_namespace_entries(root, base):
    entries = {}
    for p in rel_files(base):
        rel = p.relative_to(base)
        if len(rel.parts) < 2:
            continue
        namespace = rel.parts[0]
        entries.setdefault(namespace, []).append(file_entry(base, p))
    return entries


def main():
    manifest = {
        "schema": 1,
        "upstream": {
            "repository": "https://github.com/desht/ModularRouters",
            "tag": "v13.2.7",
            "mod_id": "modularrouters",
            "minecraft": "1.21.1",
        },
        "registries": {name: extract_registered(ROOT, rel) for name, rel in REGISTRY_SCAN.items()},
        "network_messages": sorted(p.stem for p in (ROOT / "src/main/java/me/desht/modularrouters/network/messages").glob("*.java")),
        "modules": sorted(p.stem for p in (ROOT / "src/main/java/me/desht/modularrouters/item/module").glob("*Module*.java") if p.is_file()),
        "upgrades": sorted(p.stem for p in (ROOT / "src/main/java/me/desht/modularrouters/item/upgrade").glob("*Upgrade*.java") if p.is_file()),
        "augments": sorted(p.stem for p in (ROOT / "src/main/java/me/desht/modularrouters/item/augment").glob("*.java") if p.is_file() and p.stem != "AugmentItem"),
        "smart_filters": sorted(p.stem for p in (ROOT / "src/main/java/me/desht/modularrouters/item/smartfilter").glob("*.java") if p.is_file() and p.stem != "SmartFilterItem"),
        "resources": {
            "data": resource_namespace_entries(ROOT, ROOT / "src/main/resources/data"),
            "generated_data": resource_namespace_entries(ROOT, ROOT / "src/generated/resources/data"),
            "assets": resource_namespace_entries(ROOT, ROOT / "src/main/resources/assets"),
            "generated_assets": resource_namespace_entries(ROOT, ROOT / "src/generated/resources/assets"),
        },
    }
    manifest["counts"] = {
        "registries": {k: len(v) for k, v in manifest["registries"].items()},
        "network_messages": len(manifest["network_messages"]),
        "modules": len(manifest["modules"]),
        "upgrades": len(manifest["upgrades"]),
        "augments": len(manifest["augments"]),
        "smart_filters": len(manifest["smart_filters"]),
        "resource_files": {
            section: sum(len(files) for files in manifest["resources"][section].values())
            for section in manifest["resources"]
        },
    }
    OUT.write_text(json.dumps(manifest, indent=2, ensure_ascii=False, sort_keys=True) + "\n")
    print(json.dumps(manifest["counts"], indent=2, sort_keys=True))


if __name__ == "__main__":
    main()
