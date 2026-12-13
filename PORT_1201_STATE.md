# Modular Routers Fabric 1.20.1 Port State

- Branch: `mc1.20.1` (upstream baseline: `desht/ModularRouters` tag `v12.1.1`)
- Target version: `12.1.1+mc1.20.1-fabric.1-beta.1`
- Environment: Minecraft `1.20.1`, Java `17`, Fabric Loader `0.16.10` (`>=0.15.11`), Fabric API `0.92.2+1.20.1`, Fabric Loom `1.8.13`, Team Reborn Energy `3.0.0`

## Milestones
- [x] M1: `./gradlew compileJava --no-daemon` passes on `mc1.20.1`
- [x] M2: Dedicated server smoke test (`runServer` starts, loads world, stops cleanly with 0 `NoClassDefFoundError` / crash)
- [x] M3: 28/28 core Fabric GameTests pass (`./gradlew runGametest --no-daemon` -> `All 28 required tests passed :)`)
- [x] M4: `./gradlew build --no-daemon` formal JAR passes cleanliness checks, GameTest and server smoke re-verified, branch pushed for independent review

## M4 Final Verification
- Formal JAR: `build/libs/modular-routers-fabric-12.1.1+mc1.20.1-fabric.1-beta.1.jar`
- SHA-256: `494e3872fc4fca22d144fe2b66070e7526cf9f07c79085a1a28b1aedcbef0f60`
- JAR cleanliness: `gametest=0`, `verification=0`
- `fabric.mod.json`: `"minecraft": "1.20.1"`; no `fabric-gametest`
- Required entries present: `assets/modularrouters/icon.png`, `LICENSE_modular-routers-fabric`
- GameTest: 28/28 passed (`All 28 required tests passed :)`)
- Dedicated server smoke: PASS (`Done`, clean `stop`, all dimensions saved, `log clean: 0 forbidden markers`)

## M4 Fixes Applied
- Disabled compilation of the stale 1.21.1/DataComponent-era `verification` source set; it is not part of the 1.20.1 release JAR.
- Corrected `scripts/run_server_smoke.sh` to use Java 17 by default.
- Converted the Patchouli guide-book recipe condition from Forge syntax to Fabric resource conditions.

## Known Uncovered Items
- Client real-machine screenshot verification has not been executed.
- The legacy automated `verification` harness remains unported and disabled; it is unrelated to the formal release JAR contents.

## Next Steps
1. Perform independent code review of `origin/mc1.20.1`.
2. If needed, port or replace the legacy `verification` harness separately after M4 review.
