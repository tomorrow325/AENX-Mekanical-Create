# AENX-Mekanical-Create

AENX 团队维护的 Mekanical Create 分支。源码基于 [Maixr/Mekanical-Create](https://github.com/Maixr/Mekanical-Create) 的 `feat/stress-system-0.3.0` 分支（与原作 [LangQi99/Mekanical-Create](https://github.com/LangQi99/Mekanical-Create) `v0.3.0` 版本线一致），在其基础上直接修改开发。项目初期曾反编译 0.3.0 特供构建 jar 用于比对验证，最终采用上游源码作为基准。

- **modid**：`aenx_mekanical_create`（原 `mekanicalcreate`）
- **版本**：0.4.0（新增并联应力组与多方块应力接口）
- **平台**：Minecraft 1.21.1 · NeoForge
- **协议**：MIT（继承原作协议，见 [LICENSE](LICENSE)、[NOTICE.md](NOTICE.md)）
- **作者**：MemoryTomorrow（tomorrow325）、Maixr · 原作：LangQi99

模组内容不变：连接 Create 与 Mekanism 的跨模组附属——用 Mekanism 风格的工厂、能量与物流系统，集中执行 Create 加工、序列组装和流体配方，并提供可扩展的多方块工厂。本分支包含 v0.3.0 的轴系/应力系统（KineticMachine、MachineShaft 与对应 mixin）。

## 通用动力工厂等级

单方块通用动力工厂的等级、并行路径、基础应力、FE 容量倍率和单格物品上限如下：

| 等级 | 并行路径 | 基础应力 (SU) | FE 容量倍率 | 单格上限 |
| --- | ---: | ---: | ---: | ---: |
| simulation | 1 | 256 | 1× | 64 |
| basic | 3 | 512 | 2× | 64 |
| advanced | 5 | 1024 | 4× | 64 |
| elite | 7 | 2048 | 8× | 128 |
| ultimate | 9 | 4096 | 16× | 256 |
| absolute | 11 | 8192 | 32× | 512 |
| supreme | 13 | 16384 | 64× | 1024 |
| cosmic | 15 | 32768 | 128× | 2048 |
| infinite | 17 | 65536 | 256× | 4096 |

`absolute`、`supreme`、`cosmic`、`infinite` 四级仅在 Mekanism-Extras 已加载时注册，并使用 Extras 提供的等级安装器继续升级；本模组不自产这些安装器或配方。

## 单方块应力与并联

4 级通用动力工厂的应力输入面在机器的 **Mekanism 侧配置窗口**中的“传动”子页面设置：从正面以外的五个面（后/左/右/上/下）单选一面，或设为“无”。耦合规则为**严格单面**，默认输入面为朝向右侧。

“传动”页与原生侧配置页保持同一布局：六面网格含正面锁定格，面格提示显示面名、状态与相邻方块；原生自动弹出按钮位改为**并联开关**，顶部状态条显示开关状态和组内机器数量。

- 并联默认关闭；相邻且都开启并联的通用动力工厂自动成组。
- 组内任意一台机器接入转动网络即可带动全组；全组应力只由一台锚点机上报，其他成员不重复计费。
- 多台成员均接入网络时，先按 `|RPM|`、再按网络容量择优；完全相同则按坐标稳定选择。
- 每台机器仍独立消耗 FE。应力页能量 tooltip 显示本机需求、网络容量、转速；并联开启时另显示组内需求及组内网络状态。
- 单方块工厂的基础应力阶梯从 simulation 的 256 SU 延伸到 infinite 的 65536 SU，等级读数与上表一致；速度/能量升级按对应等级基础应力继续缩放。
- 等级安装器升级会保留机器已配置的应力输入面；左、右等具体面以及“无”（`SOCKET=NONE`）状态都不会被重置为默认右侧。

## 多方块应力接口

流体通用动力工厂通过**应力接口**接入 Create 网络。应力接口可替代结构外墙中的一块普通结构方块，朝向为水平四向，轴只能连接在接口朝向面；多个接口可以并存，系统按转速绝对值、网络容量、坐标顺序选出唯一上报整结构需求的接口。

多方块需求口径保持不变：每个结构方块 256 SU，速度核心按既有比例增加需求；标准 3×3×3 结构需求为 6912 SU。接口未接网时容量和转速显示为 0；缺少接口、接口未接网或网络停转时，结构不加工、不消耗输入，并在主界面显示对应的应力警告。应力读数位于能量页签 tooltip，不新增配置页签。

## ⚠️ BREAKING：控制器不再接轴

控制器已从 Create 传动网络去轴化。旧存档中直接贴在控制器朝向面上的轴加载后不再供能，结构会停止加工；控制器也不再显示轴座或接受轴放置预览。

迁移步骤：保留现有结构与通用端口，拆除一块普通结构方块，在该位置放置应力接口并使其朝向可接入轴的一侧，再将轴接到接口朝向面。结构成形后即可恢复应力供给。缺少应力接口时结构仍可成形，便于保留并取出内部物品，但不会加工。

## ⚠️ 存档兼容性

更名后 modid 由 `mekanicalcreate` 变为 `aenx_mekanical_create`，方块/物品的注册 ID 命名空间随之改变：

- 使用原版 Mekanical Create（或旧版构建）生成的**存档无法直接加载本模组**，已放置的本模组方块会丢失；
- 创造模式蓝图、JEI 收藏等引用旧 ID 的数据同样不迁移；
- 如需保留旧存档内容，请在原存档中拆除或清空相关建筑后再切换到本分支构建；
- 在安装 Mekanism-Extras 时放置的 `absolute`、`supreme`、`cosmic`、`infinite` 工厂依赖 Extras 的注册 ID。卸载该依赖后这些 ID 不再注册，存档仍可加载，但对应位置的机器会变为空气，其余存档内容不受影响。

## 可选依赖

| 模组 | 状态 | 说明 |
| --- | --- | --- |
| Mekanism-Extras | 可选（运行时） | [lostmyself8/Mekanism-Extras](https://github.com/lostmyself8/Mekanism-Extras)，本地 jar 位于 `libs/`，开发客户端会自动加载；后续将在此之上开发联动 |
| JEI | 可选（客户端） | 配方查看与转移 |

## 开发环境

- JDK 21（Temurin 推荐）
- 构建依赖均来自公开 Maven 仓库（createmod / ithundxr / modmaven / blamejared），除 `libs/` 中的可选依赖 jar 外无需本地文件

```bash
./gradlew build        # 构建发布 jar（build/libs/）
./gradlew runClient    # 启动开发客户端
./gradlew runData      # 生成数据包资源（输出到 src/generated/resources）
./gradlew runGameTestServer  # 运行游戏内测试
```

版本矩阵（见 `gradle.properties`）：NeoForge 21.1.219+、Create 6.0.10+、Mekanism 10.7.19+、JEI（可选）19.19+。

## 目录结构

```
src/main/java/      源码（包名 io.github.langqi99.mekanicalcreate 保留以署名原作者）
src/main/resources/ assets / data（命名空间已迁移到 aenx_mekanical_create）
src/main/templates/ neoforge.mods.toml 元数据模板
libs/               可选依赖的本地 jar（Mekanism-Extras）
openspec/           OpenSpec 规格驱动开发工作流（见下）
```

## OpenSpec 工作流

本项目使用 [OpenSpec](https://github.com/Fission-AI/OpenSpec) 进行规格驱动开发：

- 修改行为前，先在 `openspec/changes/` 下创建变更提案（proposal / tasks / design / 规格增量）；
- 当前已确立的系统能力记录在 `openspec/specs/`；
- 交由 AI 助手开发时，让助手先阅读 `.zcode/` 中的 OpenSpec 技能约定（`/opsx:propose` 等）。

## 致谢与出处

- 原作 [Mekanical Create](https://github.com/LangQi99/Mekanical-Create) —— LangQi99，MIT 协议；
- 源码基准 —— [Maixr/Mekanical-Create](https://github.com/Maixr/Mekanical-Create) `feat/stress-system-0.3.0`；
- 可选依赖 [Mekanism-Extras](https://github.com/lostmyself8/Mekanism-Extras) —— Lost Myself，MIT 协议；
- 本仓库依据 MIT 协议发布，原作者署名保留在 `LICENSE`、`NOTICE.md`、`neoforge.mods.toml` 及源码包名中。
