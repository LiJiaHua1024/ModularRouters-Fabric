# Modular Routers Fabric 覆盖率矩阵（冷数据）

更新时间：2026-12-12 04:52 UTC

口径：84 行均已做上游 `v13.2.7` 源码对照；47 个 Module/Upgrade/Augment/Smart Filter 功能行、6 个跨组件边界行及 4 个网络包行均以带精确数量或状态断言的 Fabric GameTest 覆盖，60 个现有 GameTest 全部在矩阵中引用。实机列区分“联机实测”和“未单独实机”；未单独实机不代表未测试。

## Modules

| 组件名 | 源码对齐状态 | GameTest 用例名 | 实机验证状态 | 发现问题与修复 commit |
|---|---|---|---|---|
| Puller Mk1 | 已对齐 | `pullerAndSenderMoveAcrossChests` | 未单独实机；GameTest 通过 | - |
| Puller Mk2 | 已对齐 | `pullerMk2TransfersFromRemoteTarget` | 未单独实机；GameTest 通过 | - |
| Sender Mk1 | 已对齐 | `senderMk1TransfersToAdjacentChest` | 未单独实机；GameTest 通过 | - |
| Sender Mk2 | 已对齐 | `senderMk2TransfersToRemoteTarget` | 通过（联机 GUI、服务端断言、光束截图） | - |
| Sender Mk3 | 已修复 | `senderMk3TransfersAcrossDimensions; senderMk3UnloadedTargetDoesNotLoadChunkOrTransfer` | 未单独实机；GameTest 通过 | P1 未加载跨维度目标的 capability 查询未按上游语义返回空，可能被动加载区块（fb7fe9cd） |
| Distributor | 已对齐 | `distributorRoundRobinAlternatesTargets; distributorPullModeCollectsTargets` | 未单独实机；GameTest 通过 | - |
| Breaker | 已对齐 | `breakerBreaksBlockIntoRouter; breakerCannotBreakBedrock` | 通过（联机 GUI/世界运行截图） | - |
| Placer | 已对齐 | `placerPlacesBufferedBlock` | 未单独实机；GameTest 通过 | - |
| Extruder Mk1 | 已对齐 | `extruderMk1ExtendsAndRetractsWithoutDuplication` | 通过（联机 GUI/世界运行截图） | - |
| Extruder Mk2 | 已对齐 | `extruderMk2TemplateRoundTripAndMimic` | 未单独实机；GameTest 通过 | - |
| Activator | 已修复 | `activatorUsesWaterBucketOnCauldron; activatorMilksCowWithRealEntityInteraction` | 未单独实机；GameTest 通过 | P2 Fabric 运行时下 Activator 异常黑名单按 Mojang 名匹配失效（fb7fe9cd） |
| Flinger | 已对齐 | `flingerDropsExactItemWithConfiguredVelocity` | 未单独实机；GameTest 通过 | - |
| Dropper | 已对齐 | `dropperDropsBufferedItems` | 未单独实机；GameTest 通过 | - |
| Vacuum | 已对齐 | `vacuumPicksUpItems` | 未单独实机；GameTest 通过 | - |
| Void | 已对齐 | `voidModuleDeletesFilteredBufferItems` | 未单独实机；GameTest 通过 | - |
| Fluid Mk1 | 已修复 | `fluidModulePicksUpWaterIntoBucket; fluidModulePoursWaterFromBucket; fluidAdapterTransfersExactlyWholeBucketsInDroplets` | 未单独实机；GameTest 通过 | P1 分数量流体事务丢失/复制（fb7fe9cd） |
| Fluid Mk2 | 已修复 | `fluidModuleMk2PoursAtRemoteTarget` | 未单独实机；GameTest 通过 | P1 分数量流体事务丢失/复制（fb7fe9cd） |
| Energy Output | 已对齐 | `energyOutputTransfersBetweenRouters` | 未单独实机；GameTest 通过 | - |
| Energy Distributor | 已对齐 | `energyDistributorDistributesToTargets` | 通过（联机 GUI） | - |
| Player | 已对齐 | `playerModuleTransfersToOwnerInventory` | 未单独实机；GameTest 通过 | - |
| Detector | 已对齐 | `detectorEmitsConfiguredSignalLevel` | 未单独实机；GameTest 通过 | - |
| Creative | 已对齐 | `creativeModuleGeneratesExactConfiguredItems` | 未单独实机；GameTest 通过 | - |

## Upgrades

| 组件名 | 源码对齐状态 | GameTest 用例名 | 实机验证状态 | 发现问题与修复 commit |
|---|---|---|---|---|
| Speed | 已对齐 | `speedAndStackUpgradesIncreaseThroughput` | 未单独实机；GameTest 通过 | - |
| Stack | 已对齐 | `speedAndStackUpgradesIncreaseThroughput` | 未单独实机；GameTest 通过 | - |
| Camouflage | 已修复 | `upgradesAffectRouterCompilation` | 通过（石砖/玻璃伪装截图；玻璃透明性复核） | P1 Fabric Rendering API 下伪装玻璃继承 Router solid render layer 而呈不透明（fb7fe9cd） |
| Muffler | 已对齐 | `mufflerUpgradeSuppressesActiveState` | 未单独实机；GameTest 通过 | - |
| Security | 已对齐 | `upgradesAffectRouterCompilation; routerSettingsPacketRejectsUnauthorizedPlayer` | 未单独实机；GameTest 通过 | P2 网络包权限/定位器校验加固（fb7fe9cd） |
| Sync | 已对齐 | `upgradesAffectRouterCompilation; invalidSyncTuningDoesNotCrashRouter` | 未单独实机；GameTest 通过 | - |
| Fluid | 已修复 | `fluidUpgradeRaisesExactTransferRate` | 未单独实机；GameTest 通过 | P1 流体精确事务边界（fb7fe9cd） |
| Blast | 已对齐 | `blastUpgradeProtectsRouterFromExplosion` | 未单独实机；GameTest 通过 | - |
| Energy | 已修复 | `energyUpgradeAndExternalTransactionsRespectRedstoneGate` | 通过（联机 GUI 放入升级） | P1 外部能量事务绕过红石门禁/持久化（fb7fe9cd） |

## Augments

| 组件名 | 源码对齐状态 | GameTest 用例名 | 实机验证状态 | 发现问题与修复 commit |
|---|---|---|---|---|
| Regulator | 已对齐 | `regulatorAugmentPreservesConfiguredRemainder` | 未单独实机；GameTest 通过 | - |
| Range Up | 已对齐 | `rangeUpAugmentExtendsSenderRange` | 未单独实机；GameTest 通过 | - |
| Range Down | 已对齐 | `rangeDownAugmentLimitsSenderRange` | 未单独实机；GameTest 通过 | - |
| Pickup Delay | 已对齐 | `pickupDelayAugmentMarksDroppedItems` | 未单独实机；GameTest 通过 | - |
| Mimic | 已对齐 | `extruderMk2TemplateRoundTripAndMimic` | 未单独实机；GameTest 通过 | - |
| Fast Pickup | 已对齐 | `fastPickupAugmentIgnoresPickupDelay` | 未单独实机；GameTest 通过 | - |
| Redstone | 已对齐 | `redstoneAugmentHighModeGatesTransfer` | 通过（联机 GUI 切换红石模式） | - |
| Push Entities | 已对齐 | `pushingAugmentPushesEntityWithAugmentedVelocity` | 未单独实机；GameTest 通过 | - |
| Filter Round Robin | 已对齐 | `filterRoundRobinAugmentCyclesExactFilterEntries` | 未单独实机；GameTest 通过 | - |
| XP Vacuum | 已对齐 | `xpVacuumAugmentConvertsExactExperience` | 未单独实机；GameTest 通过 | - |
| Stack | 已对齐 | `stackAugmentTransfersExactDoubleAmount` | 未单独实机；GameTest 通过 | - |

## Smart Filters

| 组件名 | 源码对齐状态 | GameTest 用例名 | 实机验证状态 | 发现问题与修复 commit |
|---|---|---|---|---|
| Bulk Item | 已对齐 | `bulkItemFilterWhitelistRestrictsSender; bulkItemFilterBlacklistBlocksConfiguredItem` | 通过（联机 GUI 放入过滤器） | - |
| Mod | 已对齐 | `modFilterWhitelistMatchesModNamespace` | 未单独实机；GameTest 通过 | - |
| Tag | 已对齐 | `tagFilterWhitelistMatchesItemTag` | 未单独实机；GameTest 通过 | - |
| Inspection | 已对齐 | `inspectionFilterMatchesFoodValue` | 未单独实机；GameTest 通过 | - |
| Regex | 已修复 | `regexFilterMatchesExactItemIdPattern` | 通过（联机文本编辑/服务端断言） | P1 删除正则写错组件；P1 immutable regexList resync 崩溃（fb7fe9cd） |

## GUI / Menus

| 组件名 | 源码对齐状态 | GameTest 用例名 | 实机验证状态 | 发现问题与修复 commit |
|---|---|---|---|---|
| bulk_item_filter | 已对齐 | 无（GUI 由联机交互验证） | 通过（联机打开/截图） | - |
| mod_filter | 已对齐 | 无（GUI 由联机交互验证） | 未单独实机；源码已对照 | - |
| modular_router | 已对齐 | 无（GUI 由联机交互验证） | 通过（联机交互/截图/服务端断言） | - |
| module_activator | 已对齐 | 无（GUI 由联机交互验证） | 未单独实机；源码已对照 | - |
| module_basic | 已对齐 | 无（GUI 由联机交互验证） | 通过（Sender/Extruder 联机 GUI） | - |
| module_breaker | 已对齐 | 无（GUI 由联机交互验证） | 通过（联机点击/截图/服务端断言） | - |
| module_detector | 已对齐 | 无（GUI 由联机交互验证） | 未单独实机；源码已对照 | - |
| module_distributor | 已对齐 | 无（GUI 由联机交互验证） | 未单独实机；源码已对照 | - |
| module_extruder_2 | 已对齐 | 无（GUI 由联机交互验证） | 未单独实机；源码已对照 | - |
| module_flinger | 已对齐 | 无（GUI 由联机交互验证） | 未单独实机；源码已对照 | - |
| module_fluid | 已对齐 | 无（GUI 由联机交互验证） | 通过（联机文本 500/截图/服务端断言） | - |
| module_player | 已对齐 | 无（GUI 由联机交互验证） | 未单独实机；源码已对照 | - |
| module_vacuum | 已对齐 | 无（GUI 由联机交互验证） | 未单独实机；源码已对照 | - |
| moduleenergy_distributor | 已对齐 | 无（GUI 由联机交互验证） | 通过（联机截图） | - |
| tag_filter | 已对齐 | 无（GUI 由联机交互验证） | 未单独实机；源码已对照 | - |

## Network Messages

| 组件名 | 源码对齐状态 | GameTest 用例名 | 实机验证状态 | 发现问题与修复 commit |
|---|---|---|---|---|
| BulkFilterUpdateMessage | 已修复 | `bulkFilterPacketRejectsForgedTargetButAcceptsModuleTarget` | 未单独实机；源码已对照 | P1 恶意包可指定任意坐标读取远程容器内容到过滤器；服务端改为仅接受当前模块真实有效目标；P2 locator/menu 校验加固（fb7fe9cd） |
| FilterUpdateMessage | 已修复 | 无（网络包由联机交互/源码审计验证） | 通过（Regex 文本联机同步） | P1 非容器过滤器误判导致无法同步；P2 客户端可篡改过滤器堆叠数量；权限与交互距离校验加固（fb7fe9cd） |
| GuiSyncMessage | 已对齐 | 无（网络包由联机交互/源码审计验证） | 通过（Regex 编辑后无异常回同步） | - |
| ItemBeamMessage | 已对齐 | 无（网络包由联机交互/源码审计验证） | 通过（客户端 beams=1，光束截图） | - |
| ModuleFilterMessage | 已对齐 | 无（网络包由联机交互/源码审计验证） | 未单独实机；源码已对照 | P2 ghost-filter 物品类型/数量校验加固（fb7fe9cd） |
| ModuleSettingsMessage | 已修复 | `networkPacketsRejectInvalidOpenGuiAndMalformedModulePatch` | 通过（模块点击/文本联机同步） | P1 任意 DataComponentPatch 可改 augments/pickaxe/template 等内部组件；P2 必须匹配打开中的 ModuleMenu locator（fb7fe9cd） |
| OpenGuiMessage | 已修复 | `networkPacketsRejectInvalidOpenGuiAndMalformedModulePatch` | 通过（Router/Module/Filter 联机打开） | P1 无效/空目标可导致菜单提供器类型转换崩溃；P1 越界 router/filter slot 可触发服务端异常且网络定位器可被动加载未加载区块；P1 可远程打开超出交互距离的 Router GUI；P2 router 打开权限校验加固（fb7fe9cd） |
| PushEntityMessage | 已对齐 | 无（网络包由联机交互/源码审计验证） | 未单独实机；GameTest 覆盖服务端速度 | - |
| RouterSettingsMessage | 已修复 | `routerSettingsPacketRejectsUnauthorizedPlayer; networkPacketsRejectInvalidOpenGuiAndMalformedModulePatch` | 通过（Router 红石模式联机同步） | P1 未授权玩家可改 Router 设置；P1 可超交互距离远程修改（fb7fe9cd） |
| RouterUpgradesSyncMessage | 已对齐 | 无（网络包由联机交互/源码审计验证） | 通过（打开 Router GUI 同步升级） | - |
| SyncUpgradeSettingsMessage | 已对齐 | 无（网络包由联机交互/源码审计验证） | 未单独实机；源码已对照 | - |
| ValidateModuleMessage | 已对齐 | 无（网络包由联机交互/源码审计验证） | 未单独实机；源码已对照 | - |

## 合规与打包

| 组件名 | 源码对齐状态 | GameTest 用例名 | 实机验证状态 | 发现问题与修复 commit |
|---|---|---|---|---|
| LICENSE / MIT / Des Herriott | 已对齐 | 无 | 通过（`check_release_compliance.py` 校验最终 JAR） | - |
| Botania/Vazkii client.fx attribution | 已修复 | 无 | 通过（LICENSE/README 与 JAR 文本校验） | P2 原文件仅概述 Copyleft 并链接外部许可证，未在发布文本中明示关键条款；已嵌入 External/Attribution/Copyleft/API 条款（fb7fe9cd） |
| Freesound attribution | 已对齐 | 无 | 通过（LICENSE/README 与 JAR 文本校验） | - |
| fabric.mod.json unofficial metadata/icon/issues | 已修复 | 无 | 通过（最终 JAR metadata/icon 校验） | P2 原构建缺少重绘 icon 声明（fb7fe9cd） |
## 跨组件边界与持久化验收

| 组件名 | 源码对齐状态 | GameTest 用例名 | 实机验证状态 | 发现问题与修复 commit |
|---|---|---|---|---|
| Router/Module NBT-DataComponent 持久化 | 已对齐 | `persistenceRoundTripPreservesModulesAndSettings` | 未单独实机；GameTest 通过 | - |
| 容器满/目标缺失边界 | 已对齐 | `fullOrMissingTargetDoesNotCrashOrDuplicate` | 未单独实机；GameTest 通过 | - |
| Router 破坏掉落 | 已对齐 | `breakingConfiguredRouterDropsExactContentsWithoutDuplication` | 未单独实机；GameTest 通过 | - |
| Fabric 超大槽位容器适配 | 已修复 | `itemAdapterSupportsOversizedSlots` | 未单独实机；GameTest 通过 | P2 槽位容量钳制 64（fb7fe9cd） |
| Router 红石门禁基础行为 | 已对齐 | `pullerHonoursHighRedstoneMode` | 通过（联机 GUI 红石切换） | - |
| Sender Mk3 同维度远程补充 | 已对齐 | `senderMk3TransfersToRemoteTarget` | 未单独实机；GameTest 通过 | - |
