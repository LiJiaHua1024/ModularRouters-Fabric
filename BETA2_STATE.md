# BETA2_STATE.md

- Branch: `feat/mc1.21.1-beta2-ecosystem`
- Target version: `13.2.7+mc1.21.1-fabric.1-beta.2`
- Current step: Task 2 — Patchouli guidebook verification & fix

## Completed
- [x] Task 1: Updated `fabric.mod.json` `minecraft` dependency to exact `"1.21.1"` and version to `13.2.7+mc1.21.1-fabric.1-beta.2` across build/harnesses/scripts; removed dead `ModuleMenu` branch and blocked `ClickType.SWAP` hotbar-key / offhand-key host-module swaps from other slots; added GameTest `heldModuleMenuRejectsSwapFromOtherSlotForMainHandAndOffHand`.

## Verification Results
- Task 1: `./gradlew build runGametest --no-daemon` PASS (`86/86` GameTests in 3.680s), `check_release_compliance.py` PASS (`gametest=0`, `verification=0`), `check_review_regressions.py` PASS.
