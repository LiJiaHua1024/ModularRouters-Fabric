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
