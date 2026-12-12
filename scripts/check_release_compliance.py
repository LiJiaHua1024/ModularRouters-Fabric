#!/usr/bin/env python3
import glob, json, subprocess, sys, zipfile

jars = sorted(glob.glob('build/libs/modular-routers-fabric-13.2.7+mc1.21.1-fabric.1-beta.1.jar'))
if not jars:
    print('release jar missing', file=sys.stderr)
    sys.exit(1)
jar_path = jars[-1]
errors = []
jar_listing = subprocess.run(['jar', 'tf', jar_path], check=True, text=True, capture_output=True).stdout.splitlines()
gametest_count = sum(1 for name in jar_listing if name.endswith('.class') and '/gametest/' in '/' + name)
verification_count = sum(1 for name in jar_listing if name.endswith('.class') and '/verification/' in '/' + name)
print(f'jar tf gametest classes: {gametest_count}')
print(f'jar tf verification classes: {verification_count}')
if gametest_count != 0:
    errors.append(f'gametest classes present in release jar: {gametest_count}')
if verification_count != 0:
    errors.append(f'verification classes present in release jar: {verification_count}')

with zipfile.ZipFile(jar_path) as zf:
    names = set(zf.namelist())
    license_name = 'LICENSE_modular-routers-fabric'
    if license_name not in names:
        errors.append('missing LICENSE_modular-routers-fabric')
    else:
        license_text = zf.read(license_name).decode('utf-8')
        for needle in [
            'Copyright (c) 2016 Des Herriott',
            'Vazkii',
            'Botania License',
            'Copyleft Clause',
            'source visible',
            'Attribution Clause',
            'http://freesound.org/people/Scrampunk/sounds/345297/',
            'Unofficial Port Notice',
        ]:
            if needle not in license_text:
                errors.append(f'license missing attribution: {needle}')
    if 'assets/modularrouters/icon.png' not in names:
        errors.append('missing redrawn icon assets/modularrouters/icon.png')
    if 'fabric.mod.json' not in names:
        errors.append('missing fabric.mod.json')
    else:
        meta = json.loads(zf.read('fabric.mod.json').decode('utf-8'))
        if meta.get('name') != 'Modular Routers (Unofficial Fabric)':
            errors.append('fabric.mod.json name is not unofficial')
        if meta.get('contact', {}).get('issues') != 'https://github.com/LiJiaHua1024/ModularRouters-Fabric/issues':
            errors.append('fabric.mod.json independent issue URL incorrect')
        if meta.get('icon') != 'assets/modularrouters/icon.png':
            errors.append('fabric.mod.json icon declaration incorrect')
        if meta.get('custom', {}).get('unofficial_port') is not True:
            errors.append('fabric.mod.json unofficial_port marker missing')
        if 'fabric-gametest' in json.dumps(meta.get('entrypoints', {})):
            errors.append('fabric.mod.json contains fabric-gametest entrypoint')

if errors:
    print('release compliance: FAIL')
    for error in errors:
        print('- ' + error)
    sys.exit(1)
print(f'release compliance: PASS ({jar_path}; gametest={gametest_count}, verification={verification_count})')
