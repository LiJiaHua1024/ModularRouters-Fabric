# BETA2_STATE.md

- Branch: `feat/mc1.21.1-beta2-ecosystem`
- Target version: `13.2.7+mc1.21.1-fabric.1-beta.2`
- Current step: Completed — ready for PR review

## Completed
- [x] Task 1 (`197100c0`): Version/depends pinned to exact `1.21.1` / `beta.2`; `ModuleMenu` `ClickType.SWAP` fix + GameTest (`86/86` PASS).
- [x] Task 2 (`188699d3`): Fixed `PatchouliHelper.makePatchouliBook()` (previous reflection called `getBookStack` on `PatchouliAPI` instead of `IPatchouliAPI`); verified in-world with `Patchouli-1.21.1-93-FABRIC.jar` (`patchouliGuideBookRecipeCraft: PASS`, `patchouliGuideBookScreenOpen: PASS`, `patchouli_guide_book.png` captured); fixed `ftb_filter_system.json` icon warning.
- [x] Task 3 (`35654e9c`): Registered `jei_mod_plugin` (`JEIModularRoutersPlugin`) and `emi` (`EMIModularRoutersPlugin`) entrypoints in `fabric.mod.json` with `modCompileOnly` optional deps; ported JEI fluid ghost ingredient handling to Fabric JEI API (`FabricTypes.FLUID_STACK` / `IJeiFluidIngredient`); fixed `FilterSlot.mayPlace()` for ghost-slot validation; verified both EMI (`1.1.24+1.21.1+fabric`) and JEI (`19.76.1.484` + `mezz_config 0.7.3`) in-world ghost drops on `ModuleScreen` and `BulkItemFilterScreen` with server-side sync assertions and clean logs.
- [x] Task 4 (`4612aade`): Verified all 4 `ClientConfig` options (`alwaysShowModuleSettings`, `moduleGuiBackgroundTint`, `renderFlyingItems`, `heldRouterShowsCamoRouters`) are exposed in `ModularRoutersConfigScreen` with `ConfigHolder.saveClient()` persistence; localized title & option labels via `en_us.json` keys and added title rendering in `render()`.
- [x] Task 5: Full `scripts/verify_all.sh` PASS; formal JAR `build/libs/modular-routers-fabric-13.2.7+mc1.21.1-fabric.1-beta.2.jar` (`gametest=0`, `verification=0`, SHA-256 `22d1901127428b5837bd3ec7d2fe95a6de5ecf39235deea3a52ede4d7d233569`).

## Verification Results
- Task 1: `./gradlew build runGametest --no-daemon` PASS (`86/86` GameTests), `check_release_compliance.py` PASS, `check_review_regressions.py` PASS.
- Task 2: `./gradlew build runGametest --no-daemon` PASS (`86/86` without Patchouli), `scripts/run_inworld_ecosystem.sh` with Patchouli `1.21.1-93-FABRIC` crafted and opened guide book (`patchouli_guide_book.png`).
- Task 3: EMI in-world (`scripts/run_inworld_ecosystem.sh`) PASS (`emiModuleFilterGhostDrop`, `emiBulkFilterGhostDrop`, `emiGhostDropServerSync`, 0 forbidden log markers); JEI in-world (`jei-1.21.1-fabric-19.76.1.484.jar` + `mezz_config-1.21.1-fabric-0.7.3.jar`) PASS (`jeiModuleFilterGhostDrop`, `jeiBulkFilterGhostDrop`, `jeiGhostDropServerSync`, 0 forbidden log markers).
- Final `scripts/verify_all.sh`: PASS (build PASS, registry/asset diff 0 missing / 0 NeoForge condition refs / 0 legacy forge tag refs, 86/86 GameTests PASS, pure server smoke PASS, pure client/server smoke PASS, in-world ecosystem PASS, review static regressions PASS, release compliance PASS `gametest=0, verification=0`).
