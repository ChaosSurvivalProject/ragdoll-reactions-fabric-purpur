> ## 星穹旅驿出品 · Chaos Survival Project
> 
> 本插件/模组由 **星穹旅驿（Chaos Survival Project）** 团队开发维护。
> 遇到问题或有功能建议？请到 **GitHub** 提交 Issue 反馈，我们会尽快处理。
> This plugin/mod is developed by **星穹旅驿 (Chaos Survival Project)**. Found a bug or have a suggestion? Please report it on [GitHub Issues](https://github.com/ChaosSurvivalProject/ragdoll-reactions-fabric-purpur/issues).
> 
> 🔗 GitHub 仓库 / Repo: [https://github.com/ChaosSurvivalProject/ragdoll-reactions-fabric-purpur](https://github.com/ChaosSurvivalProject/ragdoll-reactions-fabric-purpur) ｜ 反馈 / Issues: [https://github.com/ChaosSurvivalProject/ragdoll-reactions-fabric-purpur/issues](https://github.com/ChaosSurvivalProject/ragdoll-reactions-fabric-purpur/issues)

---

# Ragdoll Reactions —— Fabric 1.21.11 + Purpur 移植版

<p align="center">
  <img src="assets/images/banner.png" alt="Ragdoll Reactions 宣传图" width="900">
</p>

> **本作品为移植 / 衍生作品**：把「受击后身体产生布娃娃物理反应」的 NeoForge 1.21.1 模组，移植为 **Fabric 1.21.11 客户端 companion mod** 并与 **Purpur 1.21.11 服务端插件**联动。原作者与原许可证见 [LICENSES/ATTRIBUTION.md](LICENSES/ATTRIBUTION.md)。

## 效果预览

<p align="center">
  <img src="assets/images/demo-crash.png" alt="撞墙布娃娃反应演示" width="420">
  <img src="assets/images/demo-explosion.png" alt="爆炸布娃娃反应演示" width="420">
</p>

> ⚠️ **图片性质说明**：以上图片为 **AI 生成的概念示意图**，用于展示目标效果与项目主题，**并非真实游戏内截图**。本仓库当前处于 M0–M1 阶段，尚无可运行的客户端/服务端构建产物，因此无法提供实机截图。待项目可运行后，请将本目录图片替换为真实截图，并同步更新本节文字。图片替换说明见 [assets/images/README.md](assets/images/README.md)。

## 一句话架构

```
Purpur 服务端插件（权威判定） --plugin message: ragdoll:main--> Fabric 客户端（纯表现）
```

**红线**：Purpur 是 Bukkit/Paper 系服务端，无法加载 Fabric 模组；Fabric 客户端无法加载 Bukkit 插件。因此产物拆成两个可独立部署的 jar + 一个共享协议模块。**没有 Sable 也能跑**（自研 Verlet 后端，接口可替换）。

## 模块结构

| 模块 | 产物 | 职责 | 部署位置 |
| --- | --- | --- | --- |
| `common/` | `ragdoll-common.jar` | 协议 POJO、配置 schema、字节编解码、枚举（零 MC 依赖） | 打入上面两个 jar，不单独部署 |
| `purpur-plugin/` | `ragdoll-purpur-plugin-1.21.11.jar` | 权威触发判定、状态机、配置、命令、权限、限流、广播 | 服务端 `plugins/` |
| `fabric-client/` | `ragdoll-fabric-client-1.21.11.jar` | 握手、ConfigSync、Verlet 布娃娃表现、相机、按键意图 | 客户端 `mods/` |

## 环境要求

| 项 | 版本 |
| --- | --- |
| Minecraft | Java Edition **1.21.11** |
| Java | **21**（两端一致） |
| 客户端 | Fabric Loader 0.18.1+、Fabric API（0.139.4+1.21.11 级）、**Mojang Mappings** |
| 服务端 | **Purpur 1.21.11**（build #2568 级，Java 21+，Paper drop-in 替代） |
| 构建 | Gradle 9.x，多模块 |

## 功能

- **受击 → 布娃娃**：撞墙 / 被碾压 / 急转向 / 爆炸 / 近战（白名单物品）/ 弹射物 / 摔落 / 插件 API。
- **服务端权威**：是否触发、伤害结算、冷却、速度上限、创造模式判定全在服务端；客户端上报的运动遥测与按键意图一律不作为触发依据。
- **配置热重载**：`/ragdoll reload` 校验后广播 `ConfigSync` 给已握手客户端。
- **优雅降级**：未装 companion mod 的原版客户端正常进服、不掉线、收不到业务包；协议版本不符的客户端关闭表现层但不踢人。
- **限流与反作弊**：单连接包/秒 + 字节/秒 + 单包长度双重限流，UUID 校验，状态包乱序丢弃。

## 命令与权限

| 命令 | 作用 | 权限 |
| --- | --- | --- |
| `/ragdoll reload` | 热重载配置并同步 | `ragdoll.admin.reload` |
| `/ragdoll trigger <player> [reason]` | 手动触发 | `ragdoll.admin.trigger` |
| `/ragdoll stop <player>` | 强制起身 | `ragdoll.admin.stop` |
| `/ragdoll dummy ...` | dummy 管理（M3 TODO） | `ragdoll.admin.dummy` |
| `/ragdoll config ...` | 查看/临时改配置（M3 TODO） | `ragdoll.admin.config` |
| `/ragdoll debug <player>` | 打印状态机/协议信息 | `ragdoll.admin.debug` |
| `/ragdoll version` | 版本信息 | 全体 |

其他权限：`ragdoll.bypass.cooldown`、`ragdoll.bypass.creative`、`ragdoll.exempt`、`ragdoll.receive`。

## 配置

服务端 `plugins/ragdoll-purpur/config.yml`。完整字段与校验见 [docs/配置规格.md](docs/配置规格.md)。关键项：

```yaml
enabled: true
sensitivity: 1.0
launch-speed-clamp: 3.0
re-trigger-cooldown-ms: 3000
affect-creative: false
damage-causes: [BLOCK_EXPLOSION, ENTITY_EXPLOSION, FLY_INTO_WALL, FALLING_BLOCK, CRAMMING]
ragdoll-on-hit-items: []          # 等价源端 datapack 物品 tag，填 namespaced id
apply-impact-damage: false        # 默认关；开启会改变 PvP 平衡
```

## 安装

1. 把 `ragdoll-purpur-plugin-1.21.11.jar` 放入 Purpur 服务端 `plugins/`，启动生成配置。
2. 玩家在客户端 `mods/` 放入 `ragdoll-fabric-client-1.21.11.jar` + Fabric API。
3. 进服后自动握手；`/ragdoll version` 验证。

部署拓扑与启动脚本见 [docs/部署拓扑.md](docs/部署拓扑.md)。

## 与原版的差异（必读）

本移植是跨加载器、跨 10 个小版本、跨进程的重构，**效果并非 1:1 复刻**。核心差异：

1. **物理保真下降**：从 Sable 的 Rapier 刚体 + sub-level 降为客户端 Verlet 骨骼表现，身体摆动为近似。
2. **命中盒不变**：布娃娃期间原版碰撞箱保持，未实现源端动态 hitbox（服务端权威不允许客户端回写）。
3. **未实现**：断肢、抓取同步、mob 布娃娃、auto-seat（详见 [docs/不可移植清单.md](docs/不可移植清单.md)）。
4. **客户端门槛**：玩家必须装 companion mod 才能看到布娃娃；原版客户端静默降级。
5. **冲击伤害默认关闭**：源端默认开启，本移植默认关闭以免影响 PvP 平衡。

## 文档索引

| 文档 | 内容 |
| --- | --- |
| [docs/源仓库分析表.md](docs/源仓库分析表.md) | M0 的 10 张表 + 对提示文"已知事实"的修正 |
| [docs/功能行为对照清单.md](docs/功能行为对照清单.md) | 受击→布娃娃的可观测行为点 |
| [docs/不可移植清单.md](docs/不可移植清单.md) | 必须降级/放弃的效果 |
| [docs/风险决策记录.md](docs/风险决策记录.md) | 六项关键决策 + 风险登记册 |
| [docs/配置规格.md](docs/配置规格.md) | 配置字段、校验、热重载、覆盖优先级 |
| [docs/字段编码对照表.md](docs/字段编码对照表.md) | 坑 B：字节对齐与往返测试 |
| [docs/API映射表.md](docs/API映射表.md) | NeoForge→Fabric/Purpur 符号映射 + Mixin 复核 |
| [docs/部署拓扑.md](docs/部署拓扑.md) | 拓扑图、jar 放置、启动脚本 |
| [docs/测试报告.md](docs/测试报告.md) | 测试矩阵与验收状态 |
| [docs/里程碑报告.md](docs/里程碑报告.md) | M0–M6 改动清单/验证结果/TODO |

## 构建

```bash
./gradlew buildAll          # 构建全部模块
./gradlew :common:test      # common 序列化单测
```

CI（`.github/workflows/build.yml`）会自动构建、跑单测、校验"jar 不交叉包含"红线并产出 SHA-256。

## 许可证

- 本移植新增代码：**Apache-2.0**。
- 上游 `ragdoll-reactions`、`sable-player-ragdoll`：Apache-2.0（保留 NOTICE 与署名）。
- 上游 `sable`：PolyForm Shield License 1.0.0（**单独保留**，本移植未引入其代码）。

详见 [LICENSES/](LICENSES/) 目录。

> 状态：**M1 骨架** —— 协议/配置/状态机/触发判定/Verlet 后端已实现并通过逻辑验证；真实 MC 渲染与 1.21.11 mixin 注入点标注 `TODO(需核实)`，需在带 Fabric API 的开发环境中对照 1.21.11 Javadoc 完成后做集成测试（见 docs/测试报告.md）。

---

## 🌌 星穹旅驿全家桶 / Chaos Survival Project

> 本插件/模组由 **星穹旅驿（Chaos Survival Project）** 出品。探索我们的全部开源项目：

- 🌐 **官方网站**：https://chaossurvivalproject.github.io/
- ⭐ **GitHub 组织 / 源码与反馈**：https://github.com/ChaosSurvivalProject
- 📦 **Modrinth 下载（24 项目）**：https://modrinth.com/organization/chaossurvivalproject
- 📖 **MC百科词条**：https://www.mcmod.cn/

遇到问题或有功能建议？请到本仓库的 [Issues](https://github.com/ChaosSurvivalProject/ragdoll-reactions-fabric-purpur/issues) 反馈 —— 星穹旅驿团队倾力维护。

*星穹旅驿出品 · 开源免费 · 欢迎 Star ⭐*
