# AENX-Mekanical-Create

AENX 团队维护的 Mekanical Create 分支。源码基于 [Maixr/Mekanical-Create](https://github.com/Maixr/Mekanical-Create) 的 `feat/stress-system-0.3.0` 分支（与原作 [LangQi99/Mekanical-Create](https://github.com/LangQi99/Mekanical-Create) `v0.3.0` 版本线一致），在其基础上直接修改开发。项目初期曾反编译 0.3.0 特供构建 jar 用于比对验证，最终采用上游源码作为基准。

- **modid**：`aenx_mekanical_create`（原 `mekanicalcreate`）
- **版本**：0.3.0（对应原作 v0.3.0 版本线）
- **平台**：Minecraft 1.21.1 · NeoForge
- **协议**：MIT（继承原作协议，见 [LICENSE](LICENSE)、[NOTICE.md](NOTICE.md)）
- **作者**：MemoryTomorrow（tomorrow325）、Maixr · 原作：LangQi99

模组内容不变：连接 Create 与 Mekanism 的跨模组附属——用 Mekanism 风格的工厂、能量与物流系统，集中执行 Create 加工、序列组装和流体配方，并提供可扩展的多方块工厂。本分支包含 v0.3.0 的轴系/应力系统（KineticMachine、MachineShaft 与对应 mixin）。

## 应力输入面（4 级通用动力工厂）

4 级通用动力工厂的应力输入面在机器的 **Mekanism 侧配置窗口**（输入/输出配置）中的"传动"子页面设置：从正面以外的五个面（后/左/右/上/下）单选一面接入 Create 传动网络，或点"清空"按钮设为"无"脱离网络。耦合规则为**严格单面**——选左面时右面不可连接，机器不传递旋转；机器只在"FE 电力 + 应力旋转"同时满足时加工。默认输入面为朝向右侧，与旧版本行为一致。

传动子页面的界面与原生侧配置页逐项对齐：

- **六面网格齐全**：正面格作为**锁定格**占位显示（深灰着色、悬停提示"正面锁定"），可点击但不产生任何配置变更，正面永久不可作为应力输入面；
- **页签互不遮挡**：进入传动页后其余类型页签保持可见可点，可直接点回原类型页；传动页签在自身为当前页时隐藏，返回后恢复原生"当前页签隐藏、其余可见"的规则；
- **顶部状态条与自动弹出按钮位保留**：传动页不支持自动弹出，状态条固定显示"无法弹出"，自动弹出按钮以灰化不可用状态占位，保证布局无空白缺口；
- **面格着色与原生一致**：未选面用灰色（同原生"无"类型）、选中面用黄色、正面锁定格用深灰，选中状态仅靠颜色表达，不额外描边；
- **面格提示为三行结构**：面名 / 选中状态 / 相邻方块名（相邻方块有物品形态时显示其图标与名称）。

### 应力读数与警告

应力需求、网络容量与当前转速三项读数显示在**机器主界面左下角能量页签的悬停提示**中，与能量信息同处一个 tooltip：

- 已耦合且网络转动时，三项均有数值；
- 应力输入面为"无"时，容量与转速显示为 0，需求仍照常显示。

当机器有加工需求但应力门槛不满足时，主界面进度条区域会叠加与"没有电力"同款式的暗化警告，悬停可看到成因：

- **未接入传动网络**：应力输入面为"无"；
- **传动网络未转动**：已接入网络但转速为零（过载停转也归入此档）。

独立的"通用传动接口"方块已移除。

## ⚠️ 存档兼容性

更名后 modid 由 `mekanicalcreate` 变为 `aenx_mekanical_create`，方块/物品的注册 ID 命名空间随之改变：

- 使用原版 Mekanical Create（或旧版构建）生成的**存档无法直接加载本模组**，已放置的本模组方块会丢失；
- 创造模式蓝图、JEI 收藏等引用旧 ID 的数据同样不迁移；
- 如需保留旧存档内容，请在原存档中拆除或清空相关建筑后再切换到本分支构建。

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
