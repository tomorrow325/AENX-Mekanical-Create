# Proposal

## Why

本模组的单方块工厂目前止步于 9 路并行的终极通用动力工厂（4096 SU / 16× FE）。已作为可选依赖引入的 Mekanism-Extras 把 Mekanism 自己的工厂等级续到了 absolute/supreme/cosmic/infinite（11/13/15/17 路），却没有对应的通用动力工厂——玩家在 Extras 环境里升到终极之后无路可走，与同屏的 Extras 工厂形成明显的等级断层。

同时，现有实现里有两个会随等级扩张而放大的隐患：等级数值硬编码在三处独立的 `FactoryTier` switch 上（每加一级要同步三处，漏一处即静默降级为 1 路 / 256 SU）；输出预占用 `ItemStackHandler`，其 `getStackLimit` 必定截断到 64，一旦单格上限提上去就会误判"塞不下"而使机器空转。

## What Changes

- 新增 4 级通用动力工厂：`absolute_` / `supreme_` / `cosmic_` / `infinite_mekanical_factory`，对应 11/13/15/17 路并行，命名与现有四级同构
- 新增等级抽象 `MekanicalFactoryTier`：自有枚举兼作 Mekanism `Attribute`，承载并行路径数 / 基础应力 / FE 倍率 / 单格上限四项数值；现有三处 `FactoryTier` switch 收口为一处
- 应力需求与 FE 容量沿现有曲线 ×2 续推：8192/16384/32768/65536 SU，32×/64×/128×/256× FE
- 单格上限随等级提升：64/64/64/128/256/512/1024/2048/4096，输入与输出同限；**槽位数保持不变**（16 输入 / 4 输出），存量存档零风险
- 新增 4 级**仅在 `mekanism_extras` 在场时注册**；安装器与升级链复用 Extras 的 `ItemExtraTierInstaller`，本模组不自产安装器与配方
- **BREAKING（对可选依赖）**：卸载 Mekanism-Extras 后，已放置的这 4 级方块失去注册 ID，存档中的机器变为空气
- 修复：等级升级时应力输入面（`SOCKET`）被重置为默认右侧——`SOCKET` 不是 `AttributeState`，`BlockStateHelper.copyStateData` 不会搬运它
- 修复：输出预占改用项目内已有的 `StackedOutputCapacity`，不再受 `ItemStackHandler` 的 64 截断影响

## Capabilities

### New Capabilities

- `mekanical-factory-tiers`: 通用动力工厂的等级阶梯本身——等级数值（并行路径、基础应力、FE 容量倍率、单格上限）、等级与方块的绑定方式、可选依赖下的条件注册与升级路径、以及跨等级升级时的仓库与应力输入面保留规则

### Modified Capabilities

- `machine-stress-socket`: "默认值与存档兼容"要求扩展——除加载旧存档外，等级升级（含安装器升级与拆装重建）后 MUST 保留玩家已配置的应力输入面，不得重置为默认右侧

## Impact

- `registry/ModBlocks`：4 个新等级方块类型与注册，等级属性挂载
- `registry/ModBlockEntities`、`registry/ModItems`、`client/ClientRenderers`、`client/jei/MekanicalCreateJeiPlugin`：新等级的注册与空值守卫（Extras 缺席时字段为空）
- `content/SimulationChamberBlockEntity`：等级取值收口、输入输出槽上限按等级配置、输出预占修复
- 新增等级枚举与 Extras 桥接类（桥接类隔离在 `ModList.isLoaded("mekanism_extras")` 守卫之后）
- 新增 `BlockMekanicalMachine.SOCKET` 的 `AttributeState` 实现
- `content/StressDemand`：应力阶梯扩展
- 资源：blockstate / model / item model / loot table / pickaxe tag / 语言条目（zh_cn、en_us）
- 测试：`gametest` 新增四条覆盖（升级全链、SOCKET 保留、单格上限、超 64 预占），Extras 缺席时自动跳过
- 文档：README 的等级表与存档兼容章节
- 不受影响：流体通用动力工厂与多方块控制器（明确排除）、`INPUT_COUNT` / `OUTPUT_COUNT` 常量、应力输入面的耦合与重传播逻辑
