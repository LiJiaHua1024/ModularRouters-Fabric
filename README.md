# Modular Routers (Unofficial Fabric)

**Unofficial Fabric 1.21.1 port of Modular Routers v13.2.7.** This project is not affiliated with, endorsed by, or supported by Des Herriott. Do **not** report Fabric-port issues upstream.

- Independent issue tracker: https://github.com/LiJiaHua1024/ModularRouters-Fabric/issues
- Upstream project: https://github.com/desht/ModularRouters
- Upstream baseline: `v13.2.7` (`MC1.21-master`)
- Mod id: `modularrouters` (kept for datapack, recipe and tag compatibility)

## Description

Modular Routers adds one block: the Modular Router, plus routing modules, upgrades, augments and smart filters. The Modular Router has a single-slot buffer and executes installed modules in order. Modules move items, fluids and energy; interact with the world; filter transfers; and provide highly configurable automation behavior.

This repository preserves the upstream feature set while porting the implementation to Fabric 1.21.1. Fabric Transfer API item/fluid storage, Team Reborn Energy, Jade and Mod Menu integration are included. NeoForge-only integrations are outside the scope of this port.

## License and attribution

The main project remains under the MIT License.

The MIT License (MIT)
Copyright (c) 2016 Des Herriott

See `LICENSE` for the complete text.

### Botania-derived code

This project includes, with minor alterations, source code from the Botania project. Code in the `me.desht.modularrouters.client.fx` package is attributable to Vazkii. The applicable Botania License terms require appropriate credit, indication of alterations, and copyleft: the project source must remain visible and redistribution/modification must be allowed. See `LICENSE` for the reproduced clauses and the [upstream Botania license](http://botaniamod.net/license.php).

### Sound attribution

This project includes the following free sound files:

- http://freesound.org/people/Scrampunk/sounds/345297/
- http://freesound.org/people/Autistic%20Lucario/sounds/142608/
- http://freesound.org/people/Reitanna/sounds/332661/

## Verification

The executable verification entrypoint is:

```bash
scripts/verify_all.sh
```

It performs the strict build, upstream/Fabric jar diff, Fabric GameTest suite, dedicated-server/client multiplayer smoke test with screenshots, and a Fabric ecosystem startup smoke test. Gradle itself is run with Java 25 because modern Loom requires it; the mod is compiled with the Java 21 toolchain. Current objective status is tracked in `PORT_STATE.md`; porting decisions and API mappings are tracked in `PORT_DECISIONS.md`.

## Branding note

No upstream CurseForge cover artwork is reused in this repository. Release artwork for this unofficial port must be newly created and clearly labeled as unofficial.
