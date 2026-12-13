# Modular Routers Fabric 1.20.1 Port State

- Branch: `mc1.20.1` (upstream baseline: `desht/ModularRouters` tag `v12.1.1`)
- Target version: `12.1.1+mc1.20.1-fabric.1-beta.1`
- Environment: Minecraft `1.20.1`, Java `17`, Fabric Loader `0.16.10` (`>=0.15.11`), Fabric API `0.92.2+1.20.1`, Fabric Loom `1.8.13`, Team Reborn Energy `3.0.0`

## Milestones
- [x] M1: `./gradlew compileJava --no-daemon` passes on `mc1.20.1`
- [x] M2: Dedicated server smoke test (`runServer` starts, loads world, stops cleanly in 44s with 0 `NoClassDefFoundError` / crash)
- [x] M3: 28/28 core Fabric GameTests pass (`./gradlew runGametest --no-daemon` -> `All 28 required tests passed :)`)
- [ ] M4: `./gradlew build` formal JAR passes (`gametest=0`, `verification=0`) + Draft PR

## Next Steps
1. Run dedicated server smoke test (`runServer`) and fix any runtime/mixin issues.
2. Port and run 25+ core Fabric GameTests covering routing buffer, Sender/Puller/Distributor/Vacuum/Placer/Breaker/Extruder/Fluid/Energy/Player modules, filters, security upgrades, and anti-dup boundaries.
3. Run `./gradlew build`, verify JAR isolation (`gametest=0`, `verification=0`), compute SHA-256, push final commit, and open Draft PR.
