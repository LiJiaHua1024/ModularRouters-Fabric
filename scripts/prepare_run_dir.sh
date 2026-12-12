#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
mkdir -p run
printf 'eula=true\n' > run/eula.txt
python3 - <<'PY'
from pathlib import Path
import re

def upsert(path, values, header=None, separator='='):
    p = Path(path)
    lines = p.read_text().splitlines() if p.exists() else ([header] if header else [])
    out = []
    seen = set()
    for line in lines:
        parts = re.split(r'[=:]', line, maxsplit=1)
        key = parts[0].strip() if len(parts) == 2 else None
        if key in values:
            if key not in seen:
                out.append(f'{key}{separator}{values[key]}')
                seen.add(key)
        else:
            out.append(line)
    out.extend(f'{k}{separator}{v}' for k, v in values.items() if k not in seen)
    p.write_text('\n'.join(out) + '\n')

upsert('run/server.properties', {
    'online-mode': 'false',
    'server-port': '25565',
}, '#Minecraft server properties', '=')
upsert('run/options.txt', {
    'onboardAccessibility': 'false',
    'skipMultiplayerWarning': 'true',
    'graphicsMode': '0',
    'renderDistance': '2',
    'simulationDistance': '5',
    'entityDistanceScaling': '0.5',
    'maxFps': '30',
    'vsync': 'false',
    'menuBackgroundBlurriness': '0',
    'chatVisibility': '2',
    'showRecipeMessages': 'false',
}, separator=':')
PY
