# BETA2_NOTES.md

## Ecosystem Dependency Availability (Fabric 1.21.1)
Checked via Modrinth API on 2026-12-13:
- **Patchouli**: `1.21.1-93-fabric` (`maven.modrinth:patchouli:1.21.1-93-fabric`, `Patchouli-1.21.1-93-FABRIC.jar`) — available.
- **JEI**: `19.76.1.484` (`mezz.jei:jei-1.21.1-fabric-api:19.76.1.484` / `maven.modrinth:jei:19.76.1.484`, `jei-1.21.1-fabric-19.76.1.484.jar`) — available.
- **EMI**: `1.1.24+1.21.1+fabric` (`maven.modrinth:emi:1.1.24+1.21.1+fabric`, `emi-1.1.24+1.21.1+fabric.jar`) — available.

## Design Decisions & Compatibility Notes

### Task 1 — Version & ModuleMenu SWAP Fix
- Pinned `minecraft` dependency to exact `"1.21.1"` and version to `13.2.7+mc1.21.1-fabric.1-beta.2` in `build.gradle`, `fabric.mod.json` (main/gametest/verification), `scripts/check_release_compliance.py`, and `scripts/check_registry_diff.py`.
- `ModuleMenu.clicked()` previously had a dead branch (`if (dragType == 40 && router == null && slot == currentSlot)` shadowed by `if (router == null && slot == currentSlot)`). Replaced with explicit main-hand (`slot == currentSlot` or `ClickType.SWAP` with `dragType == currentSlot - HOTBAR_START`) and off-hand (`ClickType.SWAP` with `dragType == 40`) guards when `router == null`.

### Task 2 — Patchouli 1.21.1 Fabric Guidebook
- Root cause bug found in `PatchouliHelper.makePatchouliBook()`: previous reflection looked up `getBookStack` on `vazkii.patchouli.api.PatchouliAPI` instead of `PatchouliAPI$IPatchouliAPI`, which would throw `NoSuchMethodException` whenever Patchouli is installed.
- Replaced with compile-only `maven.modrinth:patchouli:1.21.1-93-fabric` and direct `PatchouliAPI.get().getBookStack(BOOK_ID)` inside `PatchouliHelper` (which is only classloaded when `FabricLoader.getInstance().isModLoaded("patchouli")` is true).
- `guide_book.json` uses `fabric:load_conditions` (`fabric:all_mods_loaded: ["patchouli"]`), producing zero recipe errors without Patchouli and crafting `patchouli:guide_book` when Patchouli is present.
- In-world test with Patchouli `1.21.1-93-FABRIC` caught a `CommandSyntaxException` warning from `ftb_filter_system.json` (`en_us`/`ja_jp`) referencing `"icon": "ftbfiltersystem:smart_filter"` even when hidden by `"flag": "|mod:ftbfiltersystem"`. Updated icon to `"modularrouters:bulk_item_filter"` so Patchouli loads with zero warnings/exceptions while keeping the entry flag-gated.

### Task 3 — JEI & EMI Ghost Filter Drag-and-Drop
- Enabled `src/main/java/me/desht/modularrouters/integration/jei/**` in `build.gradle` against `modCompileOnly "mezz.jei:jei-1.21.1-fabric-api:19.76.1.484"` (the Modrinth JEI jar only ships runtime classes without the Fabric API package `mezz.jei.api.fabric.*`, whereas Jared/BlameJared Maven provides `jei-1.21.1-fabric-api`).
- Ported `JEIModularRoutersPlugin` fluid ghost support from NeoForge `NeoForgeTypes`/`FluidStack` to Fabric JEI `FabricTypes.FLUID_STACK`/`IJeiFluidIngredient` (converting to `Fluid.getBucket()` when non-empty).
- Added `EMIModularRoutersPlugin` (`emi` entrypoint) with `EmiDragDropHandler` for `ModuleScreen` and `BulkItemFilterScreen` (item + fluid bucket ghost drops + green slot target highlight) plus search aliases for modules/upgrades/augments.
- Fixed `FilterSlot.mayPlace()` to delegate directly to `!stack.isEmpty() && getItemHandler().isItemValid(getSlotIndex(), stack)`; previously `SlotItemHandler.mayPlace()` simulated `insertItem` which rejected ghost drops on `FilterSlot` during EMI/JEI drag-drop.
- Verified in-world with both EMI (`1.1.24+1.21.1+fabric`) and JEI (`19.76.1.484`, which requires `mezz_config-1.21.1-fabric-0.7.3.jar` at runtime) that ghost drops into `ModuleScreen` and `BulkItemFilterScreen` sync to the server with 0 log errors.

### Task 4 — Mod Menu ClientConfig Screen
- Audited `ClientConfig.java`: contains 4 user-configurable boolean options under `Misc` (`alwaysShowModuleSettings`, `moduleGuiBackgroundTint`, `renderFlyingItems`, `heldRouterShowsCamoRouters`).
- Updated `ModularRoutersConfigScreen` to render the localized screen title (`modularrouters.gui.config.mainTitle`), bind all 4 options to their existing `modularrouters.gui.config.*` translation keys with `CommonComponents.optionStatus`, and persist via `ConfigHolder.saveClient()` on toggle and close.
