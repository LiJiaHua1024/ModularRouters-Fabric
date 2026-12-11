# NeoForge → Fabric 移植决策（冷数据）

## 已采用映射

| NeoForge / NeoGradle 机制 | Fabric 1.21.1 方案 | 状态 |
|---|---|---|
| NeoGradle userdev | Fabric Loom + official Mojang mappings | 已采用 |
| `DeferredRegister` / `DeferredHolder` | 直接 `Registry.register(...)`；保留轻量兼容包装以避免重写全部注册点 | 已采用 |
| `IItemHandler` / `ItemStackHandler` | 模组内部槽位物品抽象 + Fabric Transfer API `Storage<ItemVariant>` 桥 | 已采用 |
| `IFluidHandler` / `FluidStack` / `FluidTank` | 模组内部 mB 语义流体抽象 + Fabric Transfer API droplets 桥（`1 mB = 81 droplets`） | 已采用 |
| `IEnergyStorage` | 内部 int FE 语义 + Team Reborn Energy API long API 桥；Team Reborn Energy 随 JAR 嵌入 | 已采用 |
| `RegisterPayloadHandlersEvent` / `PacketDistributor` | `CustomPacketPayload` + `PayloadTypeRegistry` + server/client 分离 receiver | 已采用 |
| NeoForge config spec | 自包含 JSON 配置读写 + Mod Menu 配置入口 | 已采用 |
| NeoForge event bus | 小型内部同步事件总线；玩家登录/登出由 Fabric lifecycle events 转发 | 已采用 |
| `neoforge:conditions` | `fabric:load_conditions` | 已迁移 |
| `forge:` tags | `c:` common tags | 已迁移 |
| NeoForge block entity `handleUpdateTag`/`onDataPacket` | vanilla block entity update tag 加载路径，在 `loadAdditional` 中处理同步字段 | 已采用并经联机冒烟验证 |
| NeoForge fake player | Fabric `FakePlayer` 子类 `RouterFakePlayer` | 已采用 |
| fake-player drops | `ServerLevel.addFreshEntity` mixin + thread-local router capture | 已采用并经 GameTest 验证 |
| crafting event | `ResultSlot.onTake` mixin 调用原逻辑 | 已采用；未单独自动化 crafting UI |
| NeoForge positional camouflage light | `BlockGetter#getLightEmission(BlockPos)` 小规模 mixin，仅对 `CamouflageableBlock` 改派 camouflage state | 已采用并经 GameTest 验证 |
| NeoForge explosion resistance hook | `ExplosionDamageCalculator` mixin，仅对带 Blast Upgrade 的 Router 生效 | 已采用并经 GameTest 验证 |
| NeoForge model bake/camo render | Fabric `ModelLoadingPlugin` + FRAPI `emitBlockQuads` 动态 camo | 已采用；GUI/启动冒烟通过，未做伪装外观截图对比 |
| NeoForge screen events | `ScreenEvents` hooks + 直接 slot listener 注册 | 已采用并经 GUI 冒烟验证 |
| NeoForge world render events | Fabric `WorldRenderEvents.AFTER_TRANSLUCENT` | 已采用 |
| Jade plugin | Fabric Jade `IWailaPlugin` / block data/component provider | 已采用并随生态冒烟共启动 |
| Mod Menu | `ModMenuApi` 配置入口，暴露 4 个客户端布尔配置 | 已采用并随生态冒烟共启动 |

## 已排除方案及原因

| 方案 | 原因 |
|---|---|
| 使用子代理/并行会话拆分移植 | 用户明确禁止 |
| 空方法体、注释核心逻辑、删除模块以换取编译 | 用户明确禁止 |
| Architectury/跨平台抽象重写上架 | 会扩大改动面；目标是单版本 Fabric 忠实移植 |
| NeoForge 专属联动（The One Probe、Curios、Create Aeronautics/Sable 子世界、Mekanism 化学品、FTB Filter System） | 用户明确允许跳过 |
| 继续编译上游 NeoForge testframework 测试 | API 完全依赖 NeoForge testframework；改由 Fabric GameTest 主源入口实现 |
| 直接保留 NeoForge positional `getLightEmission` / explosion API 签名 | vanilla/Fabric 无同签名方法；已用小范围行为 mixin 替代 |
| 将牛奶桶硬编码为水 | 错误语义；已移除。Fabric/vanilla 无 NeoForge 牛奶流体等价物 |

## 客观行为差异与限制

- NeoForge 专属联动未移植：The One Probe、Curios、Create Aeronautics/Sable 子世界、Mekanism 化学品、FTB Filter System。
- JEI 专用插件包未移植；EMI 仅完成共启动冒烟，未自动打开配方查看器逐项核对。Jade 与 Mod Menu 已接入并共启动。
- NeoForge 的牛奶流体在 Fabric/vanilla 无标准等价物；牛奶桶不作为可搬运牛奶流体处理。水/岩浆桶及 Fabric Transfer API 容器正常。
- 生态冒烟使用 Loom named-mapping 开发运行时且强制 strict Mixin。Lithium 0.15.4 的 `world.chunk_access` 与 `entity.inactive_navigations` 可选钩子在该 strict 开发运行时与 Fabric API/自身 synthetic bridge 冲突；脚本仅禁用这两个 Lithium 优化组，未修改 Modular Routers 或其他 mod 代码。其余 Sodium/Lithium/EMI/Jade/Mod Menu 均加载到标题界面且日志零禁用标记。
- Patchouli 为反射可选接入；本验证环境未安装 Patchouli，因此 guide book 内容未做阅读器内 GUI 验证。
- NeoForge `BlockEvent.EntityPlaceEvent` 是保护/拦截类跨模组事件，Fabric 无通用等价事件；Router 自身放置行为不变，但第三方保护 mod 不能通过该 NeoForge 事件拦截。

## 关键边界处理

- Sync Upgrade 调谐值在写入时 clamp 到数据组件合法范围 `0..19`；非法网络/测试输入不会导致存档序列化崩溃。
- `ItemStorageHandler.isItemValid` 使用模拟插入判断真实插入能力，不修改目标容器。
- 目标容器满、目标方块破坏、非法调谐值、爆炸、持久化往返均由 GameTest 覆盖。

## 环境固定事实

- Minecraft `1.21.1`，Java 编译目标/runtime 21。
- Gradle 9.9.0 与 Loom 1.20.1 需要 Java 25 仅用于运行 Gradle；项目代码以 Java 21 toolchain/`release=21` 编译。
- 验证客户端使用 `xvfb-run`；本机 NVIDIA T4 存在，但 xvfb 路径主要是软件 GLX，不把该测试解释为 GPU 硬件渲染证明。
