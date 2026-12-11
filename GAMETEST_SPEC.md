# Fabric GameTest Specification

Target: Modular Routers v13.2.7 Fabric 1.21.1 port. Every test uses `fabric-gametest-api-v1`, an empty structure, and real router block entities/items; no implementation may be stubbed to satisfy a test.

## Required coverage matrix

| Area | Required assertions |
|---|---|
| Item transport | Puller and Sender Mk1/Mk2/Mk3 move matching item counts across chests; redstone high mode suppresses work without power and permits it with power. |
| Positional modules | Distributor round-robin and pull modes hit expected targets; Breaker, Placer, Dropper, Vacuum, Void, Fluid pickup/pour, Energy Output and Energy Distributor execute their core behavior. |
| Upgrades/augments | Speed and Stack increase transfer throughput; Camouflage, Muffler, Security, Sync, Regulator, Range and Pickup Delay alter behavior without corrupting router state. Blast protection is included beyond the minimum matrix because it is an upstream router upgrade behavior. |
| Smart filters | Bulk Item Filter whitelist and blacklist, Mod Filter, Tag Filter and Inspection Filter accept/reject the expected representative items. |
| Persistence | Configured modules/upgrades/targets/buffer contents survive block entity tag serialization and data-component round trips without loss or duplication. |
| Failure boundaries | A full destination, a missing/broken destination, and invalid sync tuning do not crash or duplicate items. |

## Implemented test classes

Implementation: `src/main/java/me/desht/modularrouters/gametest/ModularRoutersGameTests.java`
Fixture helpers: `src/main/java/me/desht/modularrouters/gametest/RouterGameTestHelper.java`

Current executable suite contains 31 tests. Acceptance command:

```bash
./gradlew runGametest --no-daemon
```

Pass criterion: `All 31 required tests passed` and process exit code 0.
