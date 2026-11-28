# Design

## Context

4 级通用动力工厂（`BlockMekanicalMachine` + `SimulationChamberBlockEntity`）当前的动力耦合面写死在方块状态：`shaftFace(state) = Attribute.getFacing(state).getClockWise()`，且 `hasOppositeShaft()` 默认 true 使对面同时耦合。`MachineShaft.updateBlockState` 已实现"socket 面变化 → detachKinetics/removeSource → 重传播"的既有机制。独立的"通用传动接口"方块（`FactoryStressPortBlock`）提供轴线内联耦合与网络读数面板。应力需求体系（`StressDemand` + `MachineShaft.canRun/setDemand/workRate`）已就绪，本变更不触碰能量模型。范围仅限 4 级厂；流体/多方块控制器（`BlockMekanicalFactoryController`）行为不变。

## Goals / Non-Goals

**Goals:**

- 应力输入面可配置：`SOCKET` 方块状态属性 ∈ {NONE, BACK, LEFT, RIGHT, TOP, BOTTOM}（相对正面，6 值 × FACING 4 值 = 24 状态）
- 严格单面耦合：`hasShaftTowards` 仅 socket 绝对面；对对面（含水平对面）绝不传动
- 传动配置界面：六面网格单选（正面锁定）+ 需求/容量/RPM 读数 + 应力不足警告条
- 移除独立"通用传动接口"方块及其全部注册/类/界面/语言条目

**Non-Goals:**

- 不改能量模型（`StressDemand` 公式、`canRun`、`workRate` 语义保持）
- 不做多面同时输入、不做直通/链式（叶子节点，单面即终点）
- 不给流体/多方块控制器加可配置 socket（保持现状 clockwise + 对面耦合）
- 不新增扳手交互（配置全部走 GUI）

## Decisions

**D1：配置存方块状态属性，而非方块实体数据。**
`getRotationAxis(BlockState)` 与渲染路径拿不到方块实体位置，BE 数据会在这些纯 state 路径失效；而单面配置恰好可以用 6 值属性完整表达（此前否定 blockstate 是因为多面组合会状态爆炸，单选没有这个问题）。GUI 改配置 = `setBlock` 新状态 → `MachineShaft.updateBlockState` 现有检测（`shaftFace(previous) != shaftFace(state)`）自动断开重传播，无时序窗口。备选 BE 数据 + `hasShaftTowards` 查 BE：被否，渲染与 `getRotationAxis` 需要额外兜底。

**D2：SOCKET 相对面 → 绝对面的换算规则。**
后/左/右由 FACING 推导（后 = FACING.getOpposite()，左 = FACING 的逆时针，右 = 现状顺时针），上/下与朝向无关（TOP/BOTTOM）。`BlockMekanicalMachine.shaftFace(state)` 按此映射返回绝对 Direction，`SOCKET=NONE` 时返回 null。`KineticMachineBlock` 接口新增 `shaftFace` 可空语义的适配，`hasShaftTowards` 为 `socket 面 == side` 的严格相等。

**D3：`hasOppositeShaft` 保留在接口上，`BlockMekanicalMachine` 覆写为 false。**
多方块控制器（不在范围内）依赖默认 true 的对面耦合；只覆写 4 级厂的行为，接口签名不变，控制器零改动。

**D4：传动配置界面复用 `GuiMekanism` 底板 + 自绘六面网格。**
新建 Menu（无槽位，DataSlot 同步需求/容量/RPM）与 Screen（网格按钮 + 读数 + 警告条），模式沿用现 `MekanicalStressInterfaceMenu`/`StressInterfaceScreen` 的实现方式（它们随后随接口方块一起删除）。入口：机器主 GUI 增加按钮打开；渲染正面锁定图标。

**D5：应力不足警告自绘，不扩展 Mekanism `WarningType`。**
`WarningType` 是 Mekanism 枚举，无法注入"应力"类型。BE 侧新增 `stressStarved`（有工作需求 && `!shaft.canRun()`）经 `SyncableBoolean` 同步（与 `energyStarved` 同模式），Screen 在"没有电力"警告同位置自绘红色警告条，文案区分"未耦合/网络未转动/网络过载"三种成因。

**D6：独立接口方块整体移除。**
删除 `ModStress`、`FactoryStressPortBlock(Entity)`、`MekanicalStressInterfaceMenu`、`StressInterfaceScreen`、`StressInterfaceRenderer`、`ModMenus.STRESS_INTERFACE`、`ClientRenderers`/`MekanicalCreateClient` 的注册行、创造标签页条目与 `stress_interface.*` 语言条目。语言键 `gui...shaft.generation`（轴发电量）在当前基线已不存在，无需处理。

## Risks / Trade-offs

- [多方块厂 controller 的 `SOCKET` 属性缺失] → 控制器方块不注册该属性、不覆写 `hasOppositeShaft`，接口默认值保证其行为逐字节不变
- [玩家把 socket 切到被外壳/方块占据的面导致"看起来选了但连不上"] → 传动配置界面对被占据的面显示"受阻"状态（读数仍可选），`canRun` 警告条兜底提示
- [setBlock 触发方块重放置的副作用（邻居更新/观察者）] → 复用现有 `updateBlockState` 已验证的路径（扳手旋转也走它）；状态标志位用 flags 3|2 避免观察者误触发
- [旧存档中的独立接口方块消失] → modid 变更后旧存档本就不兼容，已在提案中声明接受
- [六面网格的 UI 点击区域映射错误（上/下面渲染透视）] → 游戏测试清单覆盖 5 面各一次选择 + 正面锁定

## Migration Plan

新属性带默认值（RIGHT），旧方块状态反序列化时自动补默认，无数据迁移。独立接口方块移除后旧存档中该方块自然消失（已接受）。回滚策略：整个 change 为一次提交，revert 即可。

## Open Questions

（无——面语义、GUI 形态、范围、移除独立方块均已由用户确认。）
