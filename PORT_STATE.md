# Modular Routers Fabric 移植状态（热数据）

> 历史移植阶段记录。当前对抗式审计/发布质量状态以 `REVIEW_STATE.md` 与 `COVERAGE_MATRIX.md` 为准。

更新时间：2026-12-12 02:07 UTC

## 当前阶段

- 上游基线：`desht/ModularRouters` tag `v13.2.7`（commit `1df4d08`）。
- 工作分支：`fabric-port-v13.2.7`。
- 当前阶段：阶段 3 已完成并合并入 `main`（merge commit `1e165d96`）。最终全量 `scripts/verify_all.sh` 已实际跑通，输出结尾为 `verify_all: PASS`；合并后的 main 分支 GitHub Actions `build` 也已通过。
- 严格约束仍生效：未派发子代理；未用空实现、删除模块或注释核心逻辑换取通过。

## 上游清单实测数字

`UPSTREAM_MANIFEST.json` 当前统计：

- blocks：2
- block entities：2
- creative tabs：1
- data components：24
- items：51（25 modules、10 upgrades、10 augments、5 smart filters 计入其中）
- menus：15
- recipes：4 个自定义配方序列化器/入口；生成配方文件数见 JAR diff（`data/` 总计 403 个上游资产/数据文件）
- sounds：3
- network messages：12

## 已通过的最近一次实测结果

以下数字来自 2026-12-11 16:01 UTC 启动、16:03 UTC 完成的最终全量 `scripts/verify_all.sh`：

1. 构建/严格 Mixin：
   - 命令：`JAVA_HOME=/usr/lib/jvm/java-25-openjdk-amd64 ./gradlew build --no-daemon`
   - 结果：`BUILD SUCCESSFUL`；所有 Loom run 配置注入 `-Dmixin.debug.verify=true -Dmixin.debug.strict=true`。
2. 双 JAR diff：
   - 命令：`python3 scripts/check_registry_diff.py`
   - 结果：`Diff missing registry ids: 0`、`Diff missing asset/data files: 0`、`NeoForge condition refs: 0`、`Legacy forge tag refs: 0`；audit-only changed file 为 `data/modularrouters/recipe/guide_book.json`（NeoForge 条件语法迁移到 Fabric 条件语法）。
3. Fabric GameTest：
   - 命令：`JAVA_HOME=/usr/lib/jvm/java-25-openjdk-amd64 ./gradlew runGametest --no-daemon`
   - 结果：`31 GAME TESTS COMPLETE`、`All 31 required tests passed :)`。
4. 双端联机冒烟：
   - 命令：`scripts/run_server_smoke.sh` 与 `scripts/run_client_server_smoke.sh`
   - 结果：server 出现 `Done`、正常 `/stop` 落盘；client automation `OK`；client/server log forbidden markers 均为 0；截图为 4 张。
5. 生态兼容：
   - 命令：`scripts/run_ecosystem_smoke.sh`
   - 历史结果：Fabric API + Sodium + Lithium + EMI + Jade + Mod Menu 到达标题界面，client rc=0，log forbidden markers 为 0。
   - 注：该早期结果曾禁用两个 Lithium 优化组，已不作为发布验收依据；当前进世界验收使用默认 Lithium 配置，结论见 `REVIEW_STATE.md`。

## GameTest 覆盖现状（31/31）

- Sender Mk1/Mk2/Mk3、Puller、红石模式；
- Distributor round-robin/pull、Dropper、Vacuum、Void、Placer、Breaker；
- Fluid pickup/pour、Energy Output/Distributor；
- Speed/Stack/Camouflage/Muffler/Security/Sync/Blast 升级及 Regulator/Range/Pickup Delay augment；
- Bulk Item/Mod/Tag/Inspection filter 黑白名单；
- Router/module/augment/filter 持久化往返与无复制；
- 目标满、目标破坏、非法调谐/红石边界。

## 当前构建产物

- Fabric JAR：`build/libs/modular-routers-fabric-13.2.7+mc1.21.1-fabric.jar`
- 上游参考 JAR：`verification/upstream/modular-routers-13.2.7+mc1.21.1.jar`（由上游 tag `v13.2.7` 本地构建）
- 截图：`verification/screenshots/router_main.png`、`module_sender.png`、`module_fluid.png`、`module_energy_distributor.png`

## 已知未完成/不可宣称项

- 独立 GitHub 仓库已创建：`LiJiaHua1024/ModularRouters-Fabric`；PR #1 已合并入 `main`；GitHub Actions `build` 在 PR 与合并后的 `main` 分支均通过（strict build + Fabric GameTest）。
- crafting `ResultSlot` owner/augment 逻辑已通过 Mixin 接入，但没有单独自动驱动 crafting UI；见 `PORT_DECISIONS.md`。
- EMI 仅共启动冒烟；未自动打开配方查看器逐项核对。
- Patchouli 未安装，guide book 阅读器 GUI 未验证。
- 其余客观差异集中记录于 `PORT_DECISIONS.md`。

## 下一步动作

1. 仓库级 Blueprint 已由用户接受并保存。
2. 发布前如需正式 release，可基于已验证 JAR 创建 GitHub Release 并补充新建的非官方封面图。
3. 后续功能修复/上游追平应在新的分支上进行。
