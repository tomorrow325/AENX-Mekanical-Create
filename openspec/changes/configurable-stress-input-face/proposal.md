# Proposal

## Why

通用动力工厂（4 级基础厂与流体/多方块控制器）的应力输入面目前写死在方块状态中（固定为朝向的顺时针面，且对面强制耦合），玩家无法选择旋转从哪个面进入机器；查看传动网络状态还需要额外放置独立的"通用传动接口"方块。需要把应力输入方向的选择与网络读数集成进机器本体，对齐 Mekanism 侧配置的操作体验。

## What Changes

- 范围仅限 **4 级通用动力工厂**（基础/高级/精英/终极，`BlockMekanicalMachine` 体系）；流体通用动力工厂与多方块控制器行为不变
- 4 级通用动力工厂新增 `SOCKET` 方块状态属性：取值 {无, 后, 左, 右, 上, 下}（相对正面），正面锁定不可选
- 新增传动配置界面：仿 Mekanism 侧配置的六面网格，从 5 个非正面中单选 1 面作为应力输入面（或设为无），并展示应力需求/网络容量/转速读数
- **BREAKING**（行为，仅 4 级厂）：`BlockMekanicalMachine` 不再提供对面耦合——严格单面：仅当前 socket 面可与轴连接，对对面插轴不再传动（例如选左面时，右面不可连接）
- 切换 socket 面（GUI 点选 → setBlock）复用 `MachineShaft.updateBlockState` 既有的断开/重传播机制
- 新增应力不足警告：机器有工作需求且 `!shaft.canRun()` 时，机器 GUI 显示与"没有电力"同款式的警告条（自绘，Mekanism `WarningType` 枚举不可扩展）
- 默认 socket = 朝向右侧（现有 clockwise 行为），旧方块无需数据迁移
- **移除**独立方块"通用传动接口"（`mekanical_factory_stress_port`）：注册、方块/方块实体类、界面与渲染器、创造标签页条目及相关语言条目全部删除；其耦合与读数职能由机器本体接管

## Capabilities

### New Capabilities

- `machine-stress-socket`: 机器应力输入面的选择与持久化（方块状态）、严格单面耦合、切面后的动力网络重传播、传动配置界面与应力不足警告

### Modified Capabilities

（无——`openspec/specs/` 目前为空，没有既有能力被修改）

## Impact

- `BlockMekanicalMachine`：注册 `SOCKET` 属性与默认值；`shaftFace`/`hasShaftTowards`/`getRotationAxis` 从 `SOCKET` 属性推导；`hasOppositeShaft` 返回 false
- `KineticMachineBlock` 接口：`hasOppositeShaft` 保留默认值 true，供多方块控制器继续使用（控制器不在范围内）
- `MachineShaft`：复用 `updateBlockState` 的 socket 面变化检测；`canRun` 语义不变
- `MachineShaftHubRenderer`：按 socket 面渲染单个 hub，移除对面渲染分支（仅影响 4 级厂）
- 新增：传动配置 Menu/Screen（六面网格 + 读数）、`stressStarved` 同步状态与警告条渲染（仅 4 级厂）
- 移除：`ModStress` 注册、`FactoryStressPortBlock(Entity)`、`MekanicalStressInterfaceMenu`、`StressInterfaceScreen`、`StressInterfaceRenderer`、`ModMenus.STRESS_INTERFACE`、创造标签页条目与相关语言条目；旧存档中已放置的该方块将消失（modid 变更后旧存档本就不兼容，已接受）
- 涉及方块实体：`SimulationChamberBlockEntity`（4 级通用动力工厂）；`MekanicalFactoryControllerBlockEntity`（流体/多方块控制器）行为不变
- 游戏测试：单面耦合、对面不可连接、切面重传播、警告状态翻转
- 存档兼容：新属性带默认值，旧方块无需迁移；modid 不变
