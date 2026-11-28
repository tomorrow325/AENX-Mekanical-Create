# AENX-Mekanical-Create

AENX 团队维护的 Mekanical Create 分支。基于原作 [LangQi99/Mekanical-Create](https://github.com/LangQi99/Mekanical-Create) **0.3.0** 构建反编译重建，并在其基础上直接修改开发。

- **modid**：`aenx_mekanical_create`（原 `mekanicalcreate`）
- **版本**：0.3.0（对应原作基线）
- **平台**：Minecraft 1.21.1 · NeoForge
- **协议**：MIT（继承原作协议，见 [LICENSE](LICENSE)）
- **作者**：MemoryTomorrow（tomorrow325）、Maixr · 原作：LangQi99

模组内容不变：连接 Create 与 Mekanism 的跨模组附属——用 Mekanism 风格的工厂、能量与物流系统，集中执行 Create 加工、序列组装和流体配方，并提供可扩展的多方块工厂。

## ⚠️ 存档兼容性

更名后 modid 由 `mekanicalcreate` 变为 `aenx_mekanical_create`，方块/物品的注册 ID 命名空间随之改变：

- 使用原版 Mekanical Create（或旧版构建）生成的**存档无法直接加载本模组**，已放置的本模组方块会丢失；
- 创造模式蓝图、JEI 收藏、代码包等引用旧 ID 的数据同样不迁移；
- 如需保留旧存档内容，请在原存档中拆除或清空相关建筑后再切换到本分支构建。

## 开发环境

- JDK 21（Temurin 推荐）
- 构建依赖均来自公开 Maven 仓库（createmod / modmaven / blamejared），无需本地 jar

```bash
./gradlew build        # 构建发布 jar（build/libs/）
./gradlew runClient    # 启动开发客户端
./gradlew runData      # 生成数据包资源（输出到 src/generated/resources）
```

版本矩阵（见 `gradle.properties`）：NeoForge 21.1.248+、Create 6.0.10+、Mekanism 10.7.19+、JEI（可选）19.19+。

## 目录结构

```
src/main/java/     反编译还原的源码（包名 io.github.langqi99.mekanicalcreate 保留以署名原作者）
src/main/resources/ assets / data（命名空间已迁移到 aenx_mekanical_create）
src/main/templates/ neoforge.mods.toml 元数据模板
openspec/           OpenSpec 规格驱动开发工作流（见下）
```

## OpenSpec 工作流

本项目使用 [OpenSpec](https://github.com/Fission-AI/OpenSpec) 进行规格驱动开发：

- 修改行为前，先在 `openspec/changes/` 下创建变更提案（proposal / tasks / design / 规格增量）；
- 当前已确立的系统能力记录在 `openspec/specs/`；
- 交由 AI 助手开发时，让助手先阅读 `AGENTS.md` 中的 OpenSpec 约定。

## 致谢与出处

- 原作 [Mekanical Create](https://github.com/LangQi99/Mekanical-Create) —— LangQi99，MIT 协议；
- 本仓库的反编译源码依据原作 MIT 协议发布，原作者署名保留在 `LICENSE`、`neoforge.mods.toml` 及源码包名中。
