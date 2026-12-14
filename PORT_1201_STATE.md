# Modular Routers Fabric 1.20.1 Security Audit State

- Branch: `mc1.20.1` (baseline `d04e5182af4441428813f0f7791f40f3da1aadef`)
- Target version: `12.1.1+mc1.20.1-fabric.1-beta.1`
- Environment: Minecraft `1.20.1`, Java `17`, Fabric Loader `0.16.10`, Fabric API `0.92.2+1.20.1`, Fabric Loom `1.8.13`

## Milestones
- [x] Baseline `./gradlew compileJava --no-daemon` passes on unmodified `d04e518`
- [x] Phase 1: 13/13 P0 fixed and covered by regression GameTests
- [x] Phase 1: `runGametest` green (41/41), committed and pushed to `origin/mc1.20.1`
- [x] Phase 2: 13/13 P1 and 6/6 P2 fixed and covered by regression tests
- [x] Final: full build, GameTest, dedicated-server smoke, JAR cleanliness, commit and push
- [x] Final patch: 4/4 P1 and 6/6 P2 fixed; `runGametest` green (60/60), full build and JAR cleanliness green

## Audit Item Matrix

| ID | Severity | Status | Regression coverage |
| --- | --- | --- | --- |
| 1 recipes-c-tags | P0 | fixed | test29_recipeConventionTagsMatchVanillaItems |
| 2 module-settings-validation | P0 | fixed | test30_moduleSettingsRejectsSensitiveKeysAndClamps |
| 3 open-gui-validation | P0 | fixed | test31_openGuiValidationEnforcesRouterAccessAndSlots |
| 4 module-menu-dupe-guards | P0 | fixed | test32_moduleMenuProtectsHostModuleAndBounds |
| 5 vacuum-negative-space | P0 | fixed | test33_vacuumDoesNotSplitWhenRouterFull |
| 6 invwrapper-extract-copy | P0 | fixed | test34_invWrapperFullStackExtractReturnsItems |
| 7 router-client-sync | P0 | fixed | test35_clientSyncTagDoesNotClearServerState |
| 8 fluid-world-transfer | P0 | fixed | test19_fluidMk1PoursWater; test20_fluidMk1PicksUpWater; test21_fluidSimulateDoesNotMutate; test36_fluidTransferRollbackOnExecutionMismatch |
| 9 energy-adapter-transaction | P0 | fixed | test37_energyAdapterTransactionAbortAndCommit |
| 10 player-module-live-lookup | P0 | fixed | test38_playerModuleUsesLiveServerLookup |
| 11 scheduler-size-sync | P0 | fixed | test39_schedulerDoesNotOverwriteTasksAfterCompaction |
| 12 crafting-owner-augment | P0 | fixed | test40_playerOwnedModuleResetReturnsAugments |
| 13 guidebook-air-guard | P0 | fixed | test41_guideBookFallsBackToPaper |
| 14 netty-bytebuf-release | P1 | fixed | test42_networkBuffersReleaseWithoutRecipients |
| 15 router-fluid-storage-cache | P1 | fixed | test43_routerFluidStorageCachedAndDynamic |
| 16 router-energy-redstone-dirty | P1 | fixed | test44_energyStorageHonoursRedstoneMode |
| 17 router-setremoved-cleanup | P1 | fixed | test45_routerRemovalCleansRuntimeState |
| 18 camo-render-data-thread-safety | P1 | fixed | test46_camouflageRenderDataAndRecursionGuard |
| 19 activator-blacklist-dropitems | P1 | fixed | test47_activatorDropsNonContiguousExtraItems |
| 20 filter-router-settings-validation | P1 | fixed | test48_routerSettingsValidation; test49_filterSettingsValidationAndBulkMerge |
| 21 filter-menu-validation | P1 | fixed | test50_filterMenuValidityHostProtectionAndQuickMove; test56_installedFilterMenuPermissionAndLiveFilterValidity |
| 22 client-hooks | P1 | fixed | test55_clientHooksRemainWired (bytecode wiring invariant) |
| 23 textfield-locale-overflow | P1 | fixed | test52_textFieldOverflowAndLocaleSafety (bytecode invariant) |
| 24 highlight-render-type | P1 | fixed | test53_highlightFaceRenderTypeUsesPositionColor (bytecode invariant) |
| 25 camo-recursion-guard | P1 | fixed | test46_camouflageRenderDataAndRecursionGuard |
| 26 lifecycle-config-modmenu | P1 | fixed | test54_packConfigAndLifecycleMetadata |
| 27 p2-router-menu-shiftmove | P2 | fixed | test51_routerMenuShiftMoveUsesFullPlayerInventory |
| 28 p2-module-screen-flush-focus | P2 | fixed | compile-time plus client startup smoke validation; no dedicated-server behavioral GameTest possible |
| 29 p2-ber-guards | P2 | fixed | compile-time plus client startup smoke validation; no dedicated-server behavioral GameTest possible |
| 30 p2-strengthen-weak-gametests | P2 | fixed | strengthened test25_playerModuleCompilesSafely; test27_voidModuleVoidsMatching; test28_securityUpgradeAndAntiDupCleanup |
| 31 p2-packmcmeta | P2 | fixed | test54_packConfigAndLifecycleMetadata |
| 32 p2-maven-order | P2 | fixed | build.gradle repository-order inspection plus full build |

## Final Patch Matrix

| ID | Severity | Status | Regression coverage |
| --- | --- | --- | --- |
| 33 client-xp-type-detection | P1 | fixed | test55_clientHooksRemainWired (bytecode wiring invariant) |
| 34 fluidmodule2-regulator-limit | P1 | fixed | test57_fluidModule2RegulatorCanExceedItemLimit |
| 35 locator-unloaded-chunk-guard | P1 | fixed | test58_unloadedLocatorDoesNotLoadChunk |
| 36 routermenu-permission-validity | P1 | fixed | test59_routerMenuStillValidRejectsUnauthorizedPlayer |
| 37 ghost-slot-clicktype-and-host-hand | P2 | fixed | test60_ghostFilterSlotsRejectSwapItemLoss |
| 38 vacuum-partial-pickup-success | P2 | fixed | implementation inspection; no dedicated GameTest requested |
| 39 activator-miss-blacklist | P2 | fixed | implementation inspection; no dedicated GameTest requested |
| 40 modmenu-render-background | P2 | fixed | compileJava; client-only visual path |
| 41 sync-upgrade-tuning-clamp | P2 | fixed | compileJava; no dedicated GameTest requested |
| 42 mouseover-help-region-reset | P2 | fixed | compileJava; client-only resize path |
