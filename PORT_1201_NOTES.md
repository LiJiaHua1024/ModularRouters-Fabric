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
