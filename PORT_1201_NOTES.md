# Modular Routers Fabric 1.20.1 Port Notes

## Upstream & Baseline
- Upstream: `https://github.com/desht/ModularRouters` tag `v12.1.1` (MIT License)
- Preserved: MIT License, Botania License (`client.fx`), Freesound attribution, custom `assets/modularrouters/icon.png`

## Key 1.20.1 Forge -> Fabric Adaptation Decisions
- **NBT vs DataComponents**: 1.20.1 uses `CompoundTag` NBT on `ItemStack` (`ItemStack.save`, `ItemStack.of`, `ItemStack.isSameItemSameTags`) and `FluidStack` (`FluidVariant.of(fluid, tag)`).
- **Transfer API & Capabilities**:
  - Items: `ItemStorage.SIDED` registered for `ModularRouterBlockEntity` via `ItemHandlerSlotStorage(bufferHandler, 0)`.
  - Fluids: `FluidStorage.SIDED` and `FluidUtil` bridged to Fabric Transfer API `FluidVariant` / droplets (`81 droplets = 1 mB`).
  - Energy: Team Reborn Energy `EnergyStorage.SIDED` (`3.0.0`) bridged via `EnergyAdapters.toFabric` / `fromFabric`.
- **Networking**: `SimpleChannel` compatibility facade over `ServerPlayNetworking` / `ClientPlayNetworking` with `PacketDistributor` (`PLAYER`, `TRACKING_CHUNK`, `TRACKING_ENTITY`, `NEAR`).
- **Config**: JSON-backed `ModConfigSpec` loaded from Fabric config dir (`modularrouters-common.json`, `modularrouters-client.json`).
- **Block/Entity/Recipe**:
  - `BlockUtil` uses Fabric `FakePlayer` and `PlayerBlockBreakEvents`.
  - `PickaxeModuleRecipe` uses `ItemTags.PICKAXES` and `IPickaxeUser.setPickaxe` copies the input pickaxe before marking `Unbreakable` (never mutates input in place).
- **Optional Integrations**:
  - TOP, Patchouli, JEI, WAILA/Jade, FFS are soft-isolated / excluded from main compile path so they never block core 1.20.1 functionality.

## 2026-12-13 Independent Security/Function Audit Repair
- Work is being done only on `mc1.20.1`; `main` is used read-only as a reference for already-reviewed repair patterns.
- Fabric API `0.92.2+1.20.1` ships flattened `c:` item tags (for example `c:iron_ingots`, `c:redstone_dusts`, `c:glass_blocks`) rather than the hierarchical names used by 1.21.x common tags.
- Recipe tag mapping uses Fabric API 1.20.1's flattened built-in convention tags where they exist (`c:iron_ingots`, `c:gold_ingots`, `c:diamonds`, `c:lapis`, `c:quartz`, `c:redstone_dusts`, `c:glass_blocks`, `c:*_dyes`). Fabric API 1.20.1 does not ship the other needed vanilla ingredient tags, so the mod supplies minimal conventional-tag compatibility entries for `gold_nuggets`, `redstone_storage_blocks`, `wooden_rods`, `obsidians`, `stones`, `slime_balls`, `blaze_rods`, `bricks`, `gunpowders`, `glowstone_dusts`, and `wooden_chests`.
## 2026-12-13 Phase 1 P0 Closure Notes
- `runGametest` now passes 41/41 server GameTests, including new regression coverage `test29`-`test41` for the 13 P0 audit items.
- `CompiledPlayerModule` owner lookup required one extra correction beyond replacing the stale weak reference: owner name/UUID are stored in root-level `Owner` NBT, so they must be read even when the module has no `modularrouters` settings subtag. `test38_playerModuleUsesLiveServerLookup` exposed and now covers this.
- The energy compatibility wrapper is necessarily best-effort for foreign non-transactional `IEnergyStorage` implementations because that API does not expose independent receive/extract rate limits. It uses `SnapshotParticipant<Long>` to keep transaction state virtual and applies only the net energy delta at outer commit; direct router energy storage already implements the native Team Reborn interface and is not wrapped.

## 2026-12-13 Phase 2 P1/P2 Closure Notes
- `runGametest` now passes 56/56 server GameTests. New regression coverage includes `test42`-`test56`; `test55` was inserted after `test56` in source order, but both execute in the same default batch.
- Client-only classes cannot be classloaded in Fabric Loader's dedicated-server GameTest environment. `test52`, `test53`, and `test55` are therefore explicit bytecode invariant tests: they inspect compiled class resources for the exact long-parse/locale constants, position-color render constants, and client hook registration references that the audit requires. They are not substitutes for visual QA, but they fail if those implementations are reverted.
- Fabric API `0.92.2+1.20.1` does not provide the newer `ClientWorldEvents` hook. Module target rendering instead tracks the current `ClientLevel` object during the client tick and resets the cached compiled positions when that object changes.
- The activator blacklist deliberately uses an `(Item, Block)` key rather than the upstream stack-frame method-name heuristic. In production Fabric runtime, intermediary method names make that heuristic unreliable and the old `"use"` fallback could blacklist `Items.AIR` against whole block classes. The blacklist is cleared on server shutdown.
- Router fluid exposure is cached as an outer `RouterFluidStorage`, but every operation dynamically re-resolves the current buffer item's `FluidStorage.ITEM` through a fresh `ContainerItemContext`, so swapping buckets/tanks in the buffer cannot leave a stale fluid capability behind.
- Filter settings packets now validate payload shape per operation, enum ordinals, module/filter slots, router permission, target dimension/loading, target distance, and target inventory existence before touching filter NBT. Bulk merge/load/clear mutate the real filter itemstack rather than a detached menu copy.
- Installed and held filter menus now validate player permission/distance/live item identity on every `stillValid` check and protect their hosting module/filter from pickup, throw, shift-move, swap, and offhand swap interactions.
- JSON config filenames are intentional for this port's custom Gson-backed `ModConfigSpec`; older `.toml` files are not migrated because they were never loadable by this JSON implementation.

## 2026-12-13 Final Validation Results
- `./gradlew build --no-daemon` passed with JDK 17.
- `./gradlew runGametest --no-daemon` passed 56/56 tests with JDK 17.
- Dedicated-server smoke reached `Done`, accepted an RCON `stop`, saved all dimensions, and the log contained zero forbidden error markers. The repository's FIFO-based smoke script could not deliver console input to the Windows Gradle-launched server, so validation used the same server run configuration with RCON shutdown instead.
- Client startup smoke reached the visible Minecraft 1.20.1 window, initialized the mod and resource manager, and shut down cleanly. The log's only exception text was the expected vanilla Realms authorization failure for the offline development account, not a mod loading or rendering failure.
- Formal jar `modular-routers-fabric-12.1.1+mc1.20.1-fabric.1-beta.1.jar` contains zero `gametest` entries, zero `verification` entries, and zero `forge:` recipe tag references; its `fabric.mod.json` depends on Minecraft `1.20.1`.
