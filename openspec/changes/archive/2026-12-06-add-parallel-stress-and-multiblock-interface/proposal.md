# Proposal

## Why

通用动力工厂目前的应力接入是"一台机器一根轴"：每台机器都要在自身应力输入面上单独贴轴，多台机器相邻摆放时也无法共享一条传动线；多方块控制器则只能从固定朝向面直接贴轴，既不能改接入面，界面里也看不到应力需求/容量/转速读数，应力不足时没有任何提示。玩家已经实测反馈"传动"子页面的自动弹出按钮是灰化的死按钮——该位置本来就是原生侧配置页的控件槽位，留空或灰化都不符合"完成弹出按钮"的预期。

## What Changes

- 应力子页面的自动弹出按钮改为**并联开关**：不再灰化占位，点击切换本机的并联状态，状态经网络包同步并在升级/读档后保留
- 单方块通用动力工厂新增**并联应力组**：相邻且都开启并联的机器自动成组；组内负载汇总到一台锚点机，只有锚点机作为 Create 网络成员上报总需求；任一成员接入网络即可让全组工作；非锚点成员不再单独计费
- 多台候选机器（含多方块接口）同时可入网时，按 **|RPM| → 网络容量 → 坐标序** 择优，取更大者作为锚点
- 多方块新增**应力接口**结构方块：可以替代普通结构方块参与成形，控制器不再直接接轴，结构的应力只能经应力接口输入
- 多方块结构允许多个应力接口并存，同样按上述判据择优，只有胜出的接口上报整结构需求
- 多方块主界面新增应力需求/网络容量/转速读数，并在应力门槛不满足时叠加与单方块同款的应力不足警告；**不新增配置界面**（不引入侧配置页或新页签）
- 多方块需求公式保持不变（体积 × 256 SU + 速度核心加成，27 块结构仍为 6912 SU）
- **BREAKING（存档行为）**：控制器不再实现 `KineticMachineBlock`，旧存档中直接贴在控制器朝向面上的轴在加载后断开，需要拆掉一块结构方块换成应力接口才能继续供能
- **BREAKING（规格变更）**：`machine-stress-socket` 中"自动弹出按钮 MUST 灰化不可用"的要求被替换为并联开关要求

## Capabilities

### New Capabilities

- `parallel-stress-groups`: 单方块通用动力工厂之间的并联组——成组条件、组内负载汇总、锚点选举、任一成员入网即可工作、非锚点零计费、组解散与重选
- `multiblock-stress-interface`: 多方块的应力接入与界面——应力接口方块替代结构方块、控制器去轴化、多接口择优、需求/容量/转速读数、应力不足警告与成因

### Modified Capabilities

- `machine-stress-socket`: 传动配置页的自动弹出按钮由"灰化不可用占位"改为可用的并联开关；页签与布局要求保持

## Impact

- `content/SimulationChamberBlockEntity`：并联标志的 NBT/升级数据/同步、组解析与锚点门控、组内需求汇总
- `content/MachineShaft`：新增仅上报组需求、锚点/非锚点两种运行模式
- 新增 `content/ParallelStressGroup`（组解析与锚点选举）与 `content/StressSourceElection`（单方块与多方块共用的择优策略）
- 新增 `network/SetStressParallelPayload`：客户端 → 服务端的并联开关同步
- `mixin/GuiSideConfigurationMixin` + 新增并联按钮与状态条文案：应力子页面的弹出按钮与顶部状态条
- `content/MekanicalFactoryMultiblockData`：应力接口位点、择优、需求/门控、`@ContainerSync` 读数字段
- 新增 `content/BlockMekanicalStressInterface`、`content/MekanicalStressInterfaceBlockEntity`：结构方块、轴座、渲染与开关
- `content/MekanicalFactoryValidator`：识别应力接口、收集位点、无接口时允许成形的 `postcheck` 规则
- `content/BlockMekanicalFactoryController`、`content/MekanicalFactoryControllerBlockEntity`：移除轴耦合与 `MachineShaft` 生命周期
- `client/FluidMekanicalFactoryScreen`、`client/StressWarningElement`：多方块读数与警告（警告元素改为可复用构造）
- 注册：`registry/ModBlocks`、`registry/ModBlockEntities`、`registry/ModItems`、`client/ClientRenderers`
- 资源：应力接口的 blockstate / block model / item model / loot table / pickaxe tag / 配方 / 语言条目（zh_cn、en_us）
- 测试：gametest 覆盖组计费、择优、任一成员入网、关闭断链、多方块接口、多接口择优、无接口警告、控制器不再接轴
- 文档：README 并联与多方块应力章节、存档迁移说明
- 与进行中的 `add-extras-factory-tiers` 冲突：两者都改 `SimulationChamberBlockEntity` 的升级数据与应力取值，需在实施顺序上协调