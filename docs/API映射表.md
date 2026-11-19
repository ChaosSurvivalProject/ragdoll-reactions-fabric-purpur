# API / 符号映射表（NeoForge 1.21.1 → Fabric 1.21.11 / Purpur）

> 所属模块：文档 / 职责：第 13 节映射表 + Mixin 复核规程（第 14 节） / 依赖：源仓库分析表。
>
> 说明：带 `TODO(需核实)` 的 1.21.11 符号表示本次离线环境无法对照 Javadoc 确认，**不得据此直接落笔**；实现时以 1.21.11 Mojang Mappings Javadoc / Fabric API 文档为准。

## 一、加载器 / 生态映射

| 源（NeoForge 1.21.1） | 目标 | 核实状态 | 定位/备注 |
| --- | --- | --- | --- |
| `@Mod(MODID)`（A:ReactionNeoForge.java:38） | `ClientModInitializer` + `fabric.mod.json` entrypoints | ✅ | 目标只做客户端入口 |
| `NeoForge.EVENT_BUS` / `@EventBusSubscriber` | Fabric API events（客户端）+ Bukkit `Listener`/`EventPriority`（服务端） | ✅ | 见分析表事件表 |
| `NetworkChannel` / `RegisterPayloadHandlersEvent`（A:ReactionNetworking.java:11） | `PayloadTypeRegistry.playC2S()/playS2C()/configuration*()`；`CustomPacketPayload.Type` + `StreamCodec` | ⚠️ 方法名按提示文第 5 节，签名 `TODO(需核实)` | 收发两端都 register |
| `DeferredRegister` / `RegistryObject` | `Registry.register` + `Identifier`；本移植尽量不注册新内容 | ✅ | 目标不注册方块/实体 |
| `Capability` / `Attachment` | 插件侧 `ConcurrentHashMap<UUID, PlayerState>` + 内存清理；客户端内存态 | ✅ | 无 sub-level 方块持久化 |
| NeoForge Config（`ReactionSettings`/`RagdollSettings`） | Purpur `config.yml` + `ConfigSync` 下发 | ✅ | 结构定义在 common |
| `distcleaner` / `EnvType.CLIENT` | `fabric.mod.json environment: client` + `@Environment(CLIENT)` | ✅ | — |
| `ServerLifecycleHooks` / `MinecraftServer` | Bukkit `Bukkit.getServer()` / `Server` | ✅ | — |
| `Player` / `ServerPlayer` / `Level` | 插件侧 Bukkit `Player`/`World`；客户端 Mojang `Player`/`ServerLevel`（仅表现） | ✅ | — |
| `ResourceLocation` | Mojang `ResourceLocation`/Fabric `Identifier`/Bukkit `NamespacedKey` 字符串统一为 `ragdoll:main` | ✅ | 通道名逐字一致 |
| NeoForge 数据包 tag（`ragdoll_on_hit.json`） | Purpur 侧 `ragdoll-on-hit-items` 白名单 | ✅ | 见配置规格 |
| `neoforge.mods.toml` | `fabric.mod.json` + `paper-plugin.yml` | ✅ | — |

## 二、1.21.11 开发者变更清单（逐条检查影响）

| 变更 | 对本移植影响 | 处理 |
| --- | --- | --- |
| GameRuleBuilder 注册表体系 + GameRuleEvents | 无（不注册 gamerule） | 不抄旧代码 |
| World Render Events 回归（提取/渲染分离） | **有**：客户端布娃娃渲染必须按新事件写 | `TODO(需核实)` 事件类全限定名；写在 render 模块 |
| 大包分片 `registerLarge(ID, CODEC, maxPacketSize)` | **有**：姿态快照超限时用 | sync.use-large-payload-split 开关 |
| RecipeSynchronization | 无 | 不用 |
| Biome Modification Environment Attributes | 无 | 不用 |
| `PayloadTypeRegistry` 四阶段方法 | **有**：注册 payload | 收发两端 register |
| 26.1 前瞻重命名 | 未来迁移 | 写迁移注释，见字段编码对照表 |

## 三、Mixin 复核规程（第 14 节，对分析表表 4 每行执行）

1. 在 1.21.11 Mojang Mappings 下找目标类新全限定名（**全部 `TODO(需核实)`**）——源端 mixin 目标为 NeoForge/1.21.1 混淆名，不能直接照搬。
2. 找目标方法新签名与描述符；`INVOKE` 注入核对 owner+desc。
3. 检查 `ordinal` 漂移；优先用命名注入点 / `@ModifyVariable` / `@WrapOperation`（是否支持 `TODO(需核实)`）。
4. **能不用 mixin 就不用**：目标仅保留两个 mixin——`ClientPayloadMixin`（坑 A FallbackProvider）与 `WorldRenderHook`（渲染）；其余全部删除。
5. 每个 mixin 写"为什么必须 / 失效降级行为"注释。
6. 用 `-Dmixin.debug=true` 验证注入命中；未命中报错（`defaultRequire:1`）。
7. access widener 按 1.21.11 Mojang 名重映射；为 26.1 去混淆预留迁移注释。

## 四、服务端权威 API（目标自建，供插件/命令调用）

| API | 语义 | 归属 |
| --- | --- | --- |
| `RagdollAPI.trigger(UUID player, TriggerReason reason, Vector3d impulse)` | 手动/插件触发布娃娃 | purpur-plugin |
| `RagdollAPI.stop(UUID player, GetupReason reason)` | 强制起身 | purpur-plugin |
| `RagdollAPI.state(UUID player)` | 查询状态机 | purpur-plugin |
| `RagdollAPI.isHandshaked(UUID player)` | 能力探测 | purpur-plugin |
| `RagdollPhysicsBackend.begin/propagate/finish` | 物理后端接口（可替换） | fabric-client |
