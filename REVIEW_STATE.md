# Modular Routers Fabric 对抗式审计状态（热数据）

更新时间：2026-12-12 08:43 UTC

## 当前阶段

- 审计分支：`devin/1797042366-adversarial-review`（基于 `main` / merge `a7342ebc`）。
- 当前阶段：5 路深度审计 26 项（4 P0、13 P1、9 P2）已全部修复并完成最终全量回归；准备提交并推送 PR #3。
- 当前实测基线：`scripts/verify_all.sh` 最终回归 `PASS`；Fabric GameTest `85/85`；Diff registry/asset 缺失 `0/0`；`neoforge:conditions`/旧 `forge:` 标签残留 `0/0`；server smoke 与 client/server smoke `PASS`；默认 Lithium + Sodium + EMI + Jade + ModMenu 真实客户端已进入联机世界，`in-world ecosystem verification: PASS`；`1920x1080` 截图 `13` 张，双端 forbidden log markers `0`；最终 beta.1 JAR 合规 `PASS`，SHA-256 `d35adab7a611ed8ce678b2062897d986d45a1bcc08235a8a6024d40634f5d231`，`gametest=0`、`verification=0`。
- 严格约束：单代理串行；未删除/弱化断言；未修改第三方模组默认配置；未以标题界面代替进世界实测。

## 已确认问题与处置

| 严重度 | 现象 | 状态 | 修复方式 |
|---|---|---|---|
| P1 | Fabric 流体容器以非 81 倍数 droplets 接收/返还时，`EXECUTE` 已提交但返回值按整 mB 向下取整，分数量流体可丢失/复制 | 已修，GameTest 通过 | `FluidStorageHandler` 先模拟并取整 mB，再按 `acceptedMb * 81` droplets 原子执行 |
| P1 | 外部 Team Reborn Energy `insert/extract` 绕过 Router 红石门禁且未 dirty，可能违反门禁/不持久化 | 已修，GameTest 通过 | `RouterEnergyBuffer` 覆写事务型 `insert/extract`；`onEnergyChanged()` 调 `setChanged()` |
| P1 | `RouterSettingsMessage` 未校验 Security Upgrade 权限，未授权客户端可改红石/eco/能量方向 | 已修，GameTest 通过 | 服务端应用前强制 `router.isPermitted(player)` |
| P1 | `ModuleSettingsMessage` 接受任意 `DataComponentPatch`，恶意客户端可改写 augments/pickaxe/template/filter 等内部组件 | 已修，GameTest 通过 | 仅允许 COMMON 与模块专用 settings component；新增恶意 patch 拒绝/合法 patch 接受 GameTest |
| P1 | `OpenGuiMessage` 对空手/空模块槽/无菜单过滤器未验证目标，菜单提供器可类型转换崩溃 | 已修，GameTest 通过 | 打开前验证目标实际为 ModuleItem 或支持菜单的 SmartFilterItem |
| P1 | Regex GUI 删除按钮写入 `REGEX_FILTER` 组件而不是 `REGEX_LIST` | 已修，实测通过 | 改为 `RegexFilter.setRegexList(..., List.copyOf(newFilters))` |
| P1 | Regex GUI resync 对 immutable list 执行 `clear()`，真实客户端抛出 `UnsupportedOperationException` | 已修，实测通过 | 初始化为 `new ArrayList<>(RegexFilter.getRegexList(...))` |
| P1 | 非容器 Regex/Mod/Tag/Inspection 过滤器没有 `AbstractSmartFilterMenu`，原网络校验误判并拒绝同步；客户端还可篡改过滤器堆叠数量 | 已修，实测通过 | `FilterUpdateMessage` 校验目标物品类型 + Router 权限，并保留服务端原堆叠数量 |
| P2 | 超大堆叠外部容器槽位容量被钳制到 64 | 已修，GameTest 通过 | `ItemStorageHandler.getSlotLimit()` 使用 Fabric `StorageView.getCapacity()` |
| P2 | Activator 沿用上游按 Mojang 方法名扫描栈帧，Fabric 生产运行时 intermediary 名称导致黑名单失效 | 已修，GameTest 回归通过 | 不再依赖运行时方法名；非空手异常黑名单物品、空手异常黑名单方块 |
| P2 | `OpenGuiMessage`/`ModuleSettingsMessage`/`BulkFilterUpdateMessage` locator 或权限校验不足 | 已修，联机实测通过 | Router 打开/模块设置/批量过滤均校验权限或精确匹配打开中的 locator/menu |
| P2 | `ModuleFilterMessage` 未校验槽位类型/合法物品，并可写入任意堆叠数量的幽灵物品 | 已修，源码审计通过 | 校验 slot 范围、`FilterSlot.mayPlace()`，幽灵堆栈固定 count=1 |
| P2 | EMI 对 4 个模组标签输出 missing translation ERROR | 已修，实测日志零 ERROR | `en_us.json` 增加 `tag.item.modularrouters.*` 翻译 |
| P2 | `fabric.mod.json` 未声明重绘图标，发布包缺少独立视觉标识 | 已修，最终 JAR 合规通过 | 新增原创 `assets/modularrouters/icon.png` 并声明 metadata icon |
| P2 | LICENSE/README 仅概述 Botania Copyleft 并链接外部许可证，未在发布文本中明示关键条款 | 已修，最终 JAR 合规通过 | LICENSE 嵌入 Botania External/Attribution/Copyleft/API 条款原文；合规脚本校验条款文本进入最终 JAR |
| P2 | `verify_all` 顺序重跑时，上轮生态实测遗留的 Sodium/Lithium 等 `run/mods` 污染裸 server/client smoke，strict 裸服误触发外部 Fabric API/Lithium 冲突 | 已修，待全量回归 | bare smoke 启动前清理 `run/mods` 与残留 Lithium 配置；生态实测仍显式复制完整生态模组 |
| P2 | 裸 client/server smoke 也执行生态专属的 EMI 检索阶段，未安装 EMI 时自动化误失败 | 已修，待全量回归 | 仅在 `emi` mod 实际加载时执行 EMI 阶段；全生态脚本仍独立断言 EMI 已加载并检索成功 |
| P2 | Range Up GameTest 把 Router/目标箱放在空结构边界外 25 格，受并行测试网格邻接影响而间歇失败 | 已修，待重复回归 | 改为结构边界内 2 格场景：先用 23 个 Range Down 将 Sender Mk2 精确降至 1 格，再以 1 个 Range Up 精确恢复到 2 格并断言数量/范围/目标/传输 |
| P2 | 旧生态标题冒烟脚本仍在 strict 开发模式挂载 Lithium，必然触发已确认为外部的 strict-only synthetic `getChunk` 冲突 | 已修 | 增加 `clientTitleProduction` 运行配置；标题冒烟使用生产模式 Mixin 行为，strict 覆盖仍保留在 build/GameTest/裸双端 smoke |
| P2 | 进世界复核截图最初为 Minecraft 默认 `854x480`，不满足高清人工复核质量 | 已修，最终回归通过 | `clientWorldVerify` 显式以 `1920x1080` 启动真实客户端，最终截图按该分辨率重新生成 |
| P1 | Camouflage 伪装成玻璃时在 Sodium/Fabric Rendering API 下呈不透明浅色方块，未继承玻璃的 cutout/translucent 渲染层 | 已修，进世界截图复核通过 | `CamouflagingModel` 在转发伪装模型 quads 时按伪装 BlockState 的 chunk render layer 覆写 Fabric `BlendMode`，保留原 quad 材质其他光照/AO 属性 |
| P1 | Sender Mk3/Fluid Mk2/Energy 等远程 targeted capability 查询未检查 `level.isLoaded(pos)`，未加载跨维度目标可能被 Fabric lookup 被动加载，偏离 NeoForge `BlockCapabilityCache` 语义 | 已修，GameTest 通过 | `BlockCapabilityCache.getCapability()` 对未加载位置直接返回 null；GameTest 断言不传输、不加载目标区块、buffer 数量不变 |
| P1 | 恶意 `OpenGuiMessage`/`MFLocator` 可携带越界 router/filter slot，触发服务端 `IndexOutOfBoundsException`；解析任意 routerPos 还可能被动加载未加载区块 | 已修，GameTest 通过 | `MFLocator` 统一做 slot 边界检查，`getRouter()` 对未加载位置直接返回 empty；GameTest 断言越界定位返回空且不加载网络坐标区块 |
| P1 | 恶意 `BulkFilterUpdateMessage` 可伪造任意 `ModuleTarget`，把远程/受保护容器内容读取进 Bulk Filter | 已修，GameTest 通过 | 服务端仅接受与当前打开模块编译后的有效目标完全一致的目标；其他坐标直接拒绝 |
| P1 | Router GUI 相关网络包未校验交互距离，可在知道坐标时远程打开/修改公开 Router 或已授权 Router | 已修，GameTest 通过 | `OpenGuiMessage`、`RouterSettingsMessage`、`FilterUpdateMessage` 对 installed-router 操作追加与 `RouterMenu.stillValid` 一致的 8 格距离校验 |

## 六类专项审计结论

| 专项 | 状态 | 结论 |
|---|---|---|
| 流体 81x 换算 | 完成 | `FluidModule`/升级保持上游 mB 语义；底层 droplets 精确换算为 `1 mB=81 droplets`。修复事务边界后，`1000 mB` 专项适配器测试精确断言 `81000` droplets。 |
| Lithium 冲突真相 | 完成 | 默认 Lithium（`0 override(s)`）在 `-Dmixin.debug.strict=true` 下崩溃于 Fabric API `fabric-data-attachment-api-v1:ServerWorldMixin` synthetic `getChunk` 与 Lithium synthetic 方法冲突；崩溃栈不含 Modular Routers。生产模式/默认运行不 strict，可进入世界并通过全生态实测。判定不是本模组冲突；未修改 Lithium 配置。 |
| 高危模块逻辑 | 完成 | Breaker/Placer/Extruder/Activator/Player/Sender Mk3/Camouflage 已对照上游并覆盖专项测试：基岩不可破坏、Extruder 往返数量精确、Activator 方块/实体真实交互、Sender Mk3 跨维度、Camouflage 石砖/玻璃实机截图。 |
| 能量与容器边界 | 完成 | Team Reborn 双向充放电、外部事务红石门禁、超大槽位、满/空容器、破坏掉落均通过精确 GameTest；未发现吞物/复制。 |
| 隐藏 AI Slop 扫描 | 完成 | `TODO`/`FIXME` 均为上游继承或非运行路径；`RangedWrapper` 的 `UnsupportedOperationException` 是 NeoForge wrapper 语义移植；`XPCollectionType.getTranslationKey()==null` 因 GUI 使用图标 hover name，不构成用户可见空实现。未发现靠空方法/恒定 false/null 阉割核心功能。 |
| 版权与打包合规 | 最终 JAR 复核通过 | 源码 LICENSE/README 含 MIT、Des Herriott、Vazkii/Botania 关键条款、Freesound 署名；`fabric.mod.json` 非官方命名、独立 issue URL、重绘 icon 已修正。最终由 `scripts/check_release_compliance.py` 直接检查 JAR 内容。 |

## 进世界实测关键记录

- 服务端：独立 dedicated server，自动化 fixture 放置 Router、远程 Sender Mk2、Fluid/Energy/Breaker/Extruder 模块、石砖/玻璃 Camouflage、独立 Extruder Router。
- 客户端：真实进入 `127.0.0.1:25565`，不是标题界面；执行 Router 主 GUI、Sender、Fluid、Energy、Breaker、Extruder、Bulk Filter、Regex GUI 的点击/文本编辑/物品放置。
- 服务端断言：Router 红石 HIGH、Sender 白名单/HIGH、Bulk Filter 入槽、Regex `^stone`、Fluid `500`、Breaker `BLOCK`、Extruder 白名单、Energy Upgrade 入槽全部同步。
- 世界截图：Sender 光束和飞行物品可见；石砖/玻璃伪装可见；Extruder 延伸可见；Jade HUD 可见；EMI 查询 `@modularrouters` 返回 52 个结果。
- 日志：最近一轮双端 forbidden markers `0`，服务器正常 `/stop` 并保存全部维度。
- 显示环境：Xvfb 本身是软件 framebuffer，无法使用 T4；自动化默认使用本机 NVIDIA Xorg `:0`，日志确认 `OpenGL Renderer: Tesla T4`。可用 `MR_FORCE_XVFB=1` 复现纯 Xvfb/llvmpipe 路径，但该路径不满足 GPU 字面组合。


## 独立三路 Code Review 16 项修复清单（本轮）

| 编号 | 严重度 | 要求摘要 | 状态 | 修复 commit |
|---:|---|---|---|---|
| 1 | P0 | Vacuum 负数 split 无限刷物品；缓冲区满/Regulator 场景零复制回归 | 已修复并回归通过：`vacuumRegulatorDoesNotDuplicateWhenBufferExceedsLimit` | `307a2e86` |
| 2 | P0 | OpenGui/held locator 权限距离绕过与菜单 stillValid 守卫 | 已修复并回归通过：`heldLocatorShapeAndSecurityMenuAccessAreRejected`、`moduleSettingsPacketRejectsRemoteRouterAccess` | `307a2e86` |
| 3 | P0 | FilterUpdateMessage 任意 DataComponent 注入 | 已修复并回归通过：`filterUpdateRejectsComponentInjectionAndBulkReplacement` | `307a2e86` |
| 4 | P1 | ItemStorage.SIDED 事务中途副作用与缓存失效；缓冲区 SnapshotParticipant | 已修复并回归通过：`routerBufferStorageSimulationHasNoCommitSideEffects` | `307a2e86` |
| 5 | P1 | 缓冲区内能量物品无法充放电 | 已修复并回归通过：`energyItemInRouterBufferChargesAndDischargesExactly` | `307a2e86` |
| 6 | P1 | 客户端 loadAdditional 伪装清除与槽位/能量上限被清空 | 已修复并回归通过：`clientSyncMarkerClearsOnlyCamouflageAndPreservesClientState` | `307a2e86` |
| 7 | P1 | Sodium 多线程网格化线程安全与 Camouflage render data | 已修复并回归通过：`camouflageableBlockEntitiesExposeThreadSafeRenderData`、`check_review_regressions.py` | `307a2e86` |
| 8 | P1 | 非分槽 Storage<ItemVariant> 模拟插入虚报容量 | 已修复并回归通过：`nonSlottedStorageRejectsNonzeroSlotAndSimulatesExactly` | `307a2e86` |
| 9 | P1 | ModuleSettingsMessage 服务端数值限幅 | 已修复并回归通过：`moduleSettingsPacketClampsNumericRanges`（含普通 0..64、流体百分比 0..100、absolute 非负、Flinger/Detector/maxTransfer） | `307a2e86` + `6d15bccd` |
| 10 | P1 | BLOCK_HILIGHT_FACE 着色器 vertex format/shader 不匹配 | 已修复并回归通过：`check_review_regressions.py`（POSITION_COLOR + POSITION_COLOR_SHADER + face 顶点无 normal） | `307a2e86` |
| 11 | P1 | 修复 2 处失效 GameTest 断言 | 已修复并回归通过：`invalidSyncTuningDoesNotCrashRouter`、`energyDistributorDistributesToTargets` | `307a2e86` |
| 12 | P2 | Scheduler 迁移到 END_SERVER_TICK | 已修复并回归通过：`runGametest` 70/70 + 双端 smoke | `307a2e86` |
| 13 | P2 | Transfer API 嵌套事务与 FluidUtil 按实际 fill 抽取 | 已修复并回归通过：`fluidAdapterTransfersExactlyWholeBucketsInDroplets`、`energyUpgradeAndExternalTransactionsRespectRedstoneGate` | `307a2e86` |
| 14 | P2 | ItemHandlerSlotStorage 校验/原子提交与 BufferHandler 邻居通知 | 已修复并回归通过：`routerBufferStorageSimulationHasNoCommitSideEffects`、`energyItemInRouterBufferChargesAndDischargesExactly` | `307a2e86` |
| 15 | P2 | 公共类客户端引用解耦，避免 dedicated server NoClassDefFoundError | 已修复并回归通过：`server smoke: PASS`（生产 runServer 无验证入口、0 forbidden markers） | `307a2e86` |
| 16 | P2 | 坐标加载检查、Activator 黑名单粒度、BER/renderer 防护、lang BOM、废弃文件清理 | 已修复并回归通过：`senderMk3UnloadedTargetDoesNotLoadChunkOrTransfer`、全套模块 GameTest、`in-world ecosystem verification: PASS`；`appendHoverText` 新 DataComponent 修正 | `307a2e86` + `6d15bccd` |

### 本轮打包硬约束

- 版本：`13.2.7+mc1.21.1-fabric.1-beta.1`。
- 正式 JAR：`gametest/` 与 `verification/` 类计数必须为 0；`fabric.mod.json` 不含 `fabric-gametest`；`LICENSE_modular-routers-fabric` 与 icon 必须存在。
- 仓库：移除 `maven.aliyun.com` 硬编码，恢复 `mavenCentral()`；`sourcesJar` 显式包含 LICENSE。


## PR #3 最终 4 点补丁（本轮）

| 编号 | 严重度 | 要求摘要 | 状态 |
|---:|---|---|---|
| 1 | P1 | 非分槽多视图 Storage 允许按 slot 提取，`slot=1` 回归测试 | 已修复并回归通过：`nonSlottedStorageExtractsFromSecondView` |
| 2 | P2 | `ItemHandlerSlotStorage.insert()` 防止超上限堆叠产生负插入量 | 已修复并回归通过 |
| 3 | P2 | Activator 空挥时仍应用物品/方块交互黑名单 | 已修复并回归通过 |
| 4 | P3 | Camouflage 颜色防递归、beam renderer null-world 防护、BufferHandler NBT contentsVersion、BLOCK_HILIGHT_FACE 静态检查截取区间 | 已修复并回归通过 |

备注：本轮同时将联机 GUI 自动化中的打开/关闭动作改为有限重试，消除单 tick 网络往返竞态；最终断言未弱化。

## 5 路深度审计 26 项修复清单（本轮）

| 编号 | 严重度 | 状态 | 精确回归测试/验证名 |
|---:|---|---|---|
| 1 | P0 Vacuum GUI NPE | 已修复 | `vacuumModuleGuiOpensWithoutNpe`（进世界） |
| 2 | P0 ModuleMenu 模块移出/丢弃刷 Augment | 已修复 | `heldModuleMenuRejectsMovingHostingModuleAndInvalidatesMovedStack` |
| 3 | P0 桶装流体向部分满储罐刷流体 | 已修复 | `fluidTransferDoesNotCreatePartialBucketFromItemContainer`、`fluidModuleDoesNotDrainBucketIntoPartiallyFilledTank` |
| 4 | P0 RouterFluidStorage 同事务复制/吞噬 | 已修复 | `routerFluidStorageReusesBufferSlotWithinTransaction` |
| 5 | P1 纯 StorageView 提取回归 | 已修复 | `pureStorageViewExtractsWithoutStorageInterface` |
| 6 | P1 Jade entrypoint/空数据 | 已修复 | `jadeHudShowsRouterModuleAndRedstone`（进世界） + 静态检查 |
| 7 | P1 拾取延迟强化配方 tag | 已修复 | `pickupDelayAugmentRecipeAcceptsSlimeBallTag` |
| 8 | P1 合成输入镐被原地改无限耐久 | 已修复 | `pickaxeModuleRecipeDoesNotMutateCraftingInput` |
| 9 | P1 item-tags 按钮错读 components | 已修复 | `senderMatchItemTagsButtonSync`（进世界） |
| 10 | P1 延迟设置关闭丢失 | 已修复 | `modulePendingSettingsFlushOnEsc`（进世界） |
| 11 | P1 路由器内 SmartFilter 修改不重编译 | 已修复 | `installedSmartFilterUpdateMarksRouterForRecompile` |
| 12 | P1 IntegerTextField/E 键行为 | 已修复 | `integerTextFieldMalformedAndOverflowInputSafe`、`regexEditorInventoryKeyStaysOpen`（进世界） |
| 13 | P1 倒流体失败吞 1000 mB | 已修复 | `fluidModuleFailedPourDoesNotDrainBucket` |
| 14 | P1 重置 PlayerModule 吞 Augment | 已修复 | `playerModuleResetReturnsAugmentsWhenPlayerOwned` |
| 15 | P1 ItemStackHandler 反序列化残留旧槽 | 已修复 | `itemStackHandlerDeserializeClearsStaleSlots` |
| 16 | P1 CompiledPlayerModule 监听器泄漏 | 已修复 | `removingRouterUnregistersCompiledPlayerModuleListeners` |
| 17 | P1 流体 XP 检测时机/桶物品 | 已修复 | `filledBucketUsesFluidBucketItemForNonWaterFluids` + `SERVER_STARTING` 静态检查 |
| 18 | P2 Extruder2 模板计数 | 已修复 | `check_review_regressions.py` |
| 19 | P2 Bulk Filter quick-move | 已修复 | `check_review_regressions.py` + 双端 GUI 回归 |
| 20 | P2 FloatTextField locale | 已修复 | `check_review_regressions.py` |
| 21 | P2 FilterUpdate 保留非过滤组件 | 已修复 | `check_review_regressions.py` + 既有 filter update GameTest |
| 22 | P2 MouseOverHelp 坐标偏移 | 已修复 | 源码修正 + 双端 GUI 回归 |
| 23 | P2 RouterMenu shift-insert 范围 | 已修复 | `check_review_regressions.py` + 双端 GUI 回归 |
| 24 | P2 giveItemToPlayer 客户端守卫 | 已修复 | `check_review_regressions.py` |
| 25 | P2 服务器停止清理/Scheduler overwrite | 已修复 | `schedulerExecutesMultipleSameTickTasksWithoutOverwrite` + `SERVER_STOPPED` 静态检查 |
| 26 | P2 SYNC_TUNING/config/ModMenu/Vacuum/Jade 实机 | 已修复 | `invalidSyncTuningDoesNotCrashRouter`、`vacuumModuleGuiOpensWithoutNpe`、`jadeHudShowsRouterModuleAndRedstone`、静态检查 |

### 本轮最终验证记录

- `scripts/verify_all.sh`：`verify_all: PASS`。
- GameTest：`85/85`，`All 85 required tests passed`。
- 双端冒烟：`server smoke: PASS`、`client/server smoke: PASS`。
- 全生态进世界：`in-world ecosystem verification: PASS`；`vacuumModuleGuiOpensWithoutNpe: PASS`；`jadeHudShowsRouterModuleAndRedstone: PASS`；`senderMatchItemTagsButtonSync: PASS`；`modulePendingSettingsFlushOnEsc: PASS`；`integerTextFieldMalformedAndOverflowInputSafe: PASS`；`regexEditorInventoryKeyStaysOpen: PASS`。
- Jade 捕获文本：`Modular Router / Modules: 6 / Redstone Mode: Always / 14 Stone`。
- release compliance：`PASS`；正式 JAR 内 `gametest=0`、`verification=0`。

## 当前待办

提交并推送最终修复 commit 到 PR #3；不合并。

## 停止条件触发情况

- 未触发。没有同一 P0/P1 连续 3 轮未收敛；没有发现本模组侧无法解决的 Sodium/默认 Lithium 冲突；没有发现 Fabric 1.21.1 缺失上游核心机制。
