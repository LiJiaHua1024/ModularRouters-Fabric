# BETA2_STATE.md

- Branch: `feat/mc1.21.1-beta2-ecosystem`
- Target version: `13.2.7+mc1.21.1-fabric.1-beta.2`
- Current step: Task 3 — JEI & EMI ghost filter slot drag-and-drop integration

## Completed
- [x] Task 1 (`197100c0`): Version/depends pinned to exact `1.21.1` / `beta.2`; `ModuleMenu` `ClickType.SWAP` fix + GameTest (`86/86` PASS).
- [x] Task 2: Fixed `PatchouliHelper.makePatchouliBook()` (previous reflection called `getBookStack` on `PatchouliAPI` instead of `IPatchouliAPI`); verified in-world with `Patchouli-1.21.1-93-FABRIC.jar` (`patchouliGuideBookRecipeCraft: PASS`, `patchouliGuideBookScreenOpen: PASS`, `patchouli_guide_book.png` captured); fixed `ftb_filter_system.json` icon warning.

## Verification Results
- Task 1: `./gradlew build runGametest --no-daemon` PASS (`86/86` GameTests), `check_release_compliance.py` PASS, `check_review_regressions.py` PASS.
- Task 2: `./gradlew build runGametest --no-daemon` PASS (`86/86` without Patchouli), `scripts/run_inworld_ecosystem.sh` with Patchouli `1.21.1-93-FABRIC` crafted and opened guide book (`patchouli_guide_book.png`).
