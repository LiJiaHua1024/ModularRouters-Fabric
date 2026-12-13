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
- **Config**: TOML-backed `ModConfigSpec` loaded from Fabric config dir (`modularrouters-common.toml`, `modularrouters-client.toml`).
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
