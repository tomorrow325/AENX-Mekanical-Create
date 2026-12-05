# Design

## Context

见 `proposal.md` — Why。当前实现有三条约束决定本设计形状：

1. **应力已是"一台机器一根轴"**。`BlockMekanicalMachine.SOCKET` 决定唯一输入面，`KineticMachineBlock.hasShaftTowards` 严格单面，`MachineShaft` 是机器坐标上的 `KineticBlockEntity`，`KineticNetworkMixin` 把 Create 的方块查询重定向到它。机器之间没有共享应力账目的结构。
2. **多方块控制器直连轴**。`BlockMekanicalFactoryController.shaftFace(state)` 返回 `Attribute.getFacing(state)`，`hasOppositeShaft` 为 false，控制器自己持有 `MachineShaft` 并在 `tick` 里 `shaft.setDemand(requiredStressSu())`。控制器不是 `ISideConfiguration`、没有 `configComponent`，因此打不开原生侧配置窗口。
3. **`MekanicalFactoryValidator` 以"是否找到 port"决定成形**。`postcheck` 里 `foundPort` 为 false 直接失败，所以"无接口也能成形"需要新规则。

已确认的口径（来谈判定稿）：并联只在单方块机器之间成立；多方块不参与并联；锚点竞争取 `|RPM| → 网络容量 → 坐标`；多方块需求数值不变；多方块不加配置界面。

## Goals / Non-Goals

**Goals:**

- 单方块机器之间共享应力账目，组内只计一次费，任一成员入网即可工作
- 并联开关可持久化、可同步、可升级保留
- 多方块改由可替代结构方块的应力接口供能，控制器不再直接接轴
- 多方块界面能读出需求/容量/转速并给出应力不足警告

**Non-Goals:**

- 不改变 Create 网络自身的应力分配算法
- 不改变多方块的体积计费公式与核心加成
- 不为多方块新增配置界面或页签
- 不让多方块参与单方块并联组
- 不处理跨维度网络

## Decisions

### 1. 并联组用"每 tick 现场 BFS"解析，不持久化组成员

`SimulationChamberBlockEntity` 只持久化一个 `parallel` 布尔；组关系由 `ParallelStressGroup` 每 tick 从本机坐标出发 BFS 得到。BFS 只穿行"通用动力工厂 + 并联开"的方块，遇到其他类型或并联关闭即停。

**为什么不持久化成员列表**：相邻方块可以随时被破坏、替换、旋转，缓存列表需要失效协议，而 BFS 半径上限 64 本身很便宜（旧版 `FactoryStressPortBlockEntity.computeGroupDemand` 就是每 5 tick 做一次同样的事）。

**为什么不用方块更新事件维护**：事件会漏掉"区块未加载时变化"的情况，BFS 天然对未加载区块返回空，行为更容易预测。

**代价**：每 tick 每台机器一次 BFS；用 `recomputeTimer` 限流到 5 tick，与旧版一致。

### 2. 锚点选举抽成 `StressSourceElection`，单方块与多方块共用

判据顺序固定为 `|RPM| → 网络容量 → 坐标`。比较对象是"候选源"：单方块是已入网的成员机器，多方块是已接轴的应力接口。两者都实现同一接口（`networkRpm()` / `networkCapacity()` / `pos()`），选举逻辑一份代码。

**为什么不用"先到先得"**：玩家明确要求取速度和应力更大者，且多接口场景下有真实的容量差异，先到先得会让弱网络拖住整组。

**为什么坐标用作最终 tie-break**：不加这一层，转速与容量完全相同的两个源会让选举结果在每次重算中抖动，成员加工进度跟着抖动。

### 3. 非锚点 `shaft.demand = 0`，但保留自身 FE 结算

`MachineShaft.setDemand` 的语义就是"本机向网络报多少"。非锚点报 0 即可避免二次计费；它自己的 `energyContainer` 仍按 `workRate` 扣 FE，所以并联成员并不是"免费加工"。

**为什么不给非锚点建一条独立的"从锚点取电"通道**：FE 本来就走 Mekanism 自己的能量容器，与 Create 网络无关，不需要新建通道。

**代价**：非锚点机器自身的轴不转，视觉上像没动力。用 goggles 增加"并联：由组内供能"一行缓解，不改变渲染。

### 4. 并联开关走自定义网络包，不复用 `PacketEjectConfiguration`

原生弹出按钮点击的是 `PacketEjectConfiguration(currentType)`，改的是 `ConfigInfo.ejecting`，与应力无关。复用它会让"并联"变成"物品弹出"。

新增 `SetStressParallelPayload(pos, parallel)`，与既有 `SetStressSocketPayload` 同构（同一个 `StreamCodec` 套路、同一个 `playToServer` 注册点），服务端校验距离与方块类型后写方块实体 NBT。

**为什么不用方块状态**：并联状态只影响应力，不影响模型或碰撞，放方块状态会污染 blockstate 变体并触发不必要的 `setBlock` 与邻居更新。

### 5. 应力接口是真实方块，可替代结构方块

新增 `BlockMekanicalStressInterface` + `MekanicalStressInterfaceBlockEntity`。方块带 `FACING`（水平四向），validator 给它 `CasingType.VALVE` 并计入 `foundPort`，从而可以在框架位置替代普通结构方块。贴轴走 `KineticMachineBlock`，轴座渲染复用 `MachineShaftHubRenderer`。

**为什么不复用现有的 `mekanical_factory_port`**：那是带四种传输模式的物品/流体/能量/催化接口，有 `MODE` 状态与右键切换语义，把应力塞进去会让一个方块承担两种互不相关的配置。

**为什么允许替代任意结构方块**：玩家已经在建好的结构上改线，替换一块比拆掉重建整个结构便宜得多。

**代价**：新增方块注册、资源与配方，工作量是本次最大的一块。

### 6. 无接口时结构仍成形，但 `postcheck` 不再强制 `foundPort`

`MekanicalFactoryValidator.postcheck` 当前对 `foundPort` 缺失直接 `fail`。改为：`foundPort` 缺失时记录 `stressInterfaceAbsent = true` 但仍返回 `SUCCESS`；由 `MekanicalFactoryMultiblockData.requiredStressSu()` 在无接口时返回 `-1` 之类的哨兵（或单独的 `hasStressInterface()` 查询），让 tick 走"应力门槛不满足"分支。

**为什么不直接禁止成形**：旧存档里有大量没有接口的结构，禁成形等于让它们全部失效；而且玩家在补接口之前应该还能取回机器里的东西。

### 7. 控制器去轴化，但保留接口能力

`BlockMekanicalFactoryController` 移除 `implements KineticMachineBlock`；`MekanicalFactoryControllerBlockEntity` 移除 `KineticMachine`、`shaft` 字段与全部轴生命周期（`setLevel` / `setBlockState` / `onChunkUnloaded` / `setRemoved` / `clearRemoved` / `onUpdateClient` / `getReducedUpdateTag` / `handleUpdateTag` 中的 shaft 部分）。`ClientRenderers` 把控制器的 `MachineShaftHubRenderer` 注册换成应力接口的渲染器。

**为什么不是"控制器保留轴但忽略它"**：那会让玩家以为控制器还能接轴，而实际上轴不生效，属于静默错误。

**代价**：这是 BREAKING，旧存档控制器旁的轴会失效，README 必须写清楚。

### 8. 多方块读数与警告复用现有元素

`StressWarningElement` 当前硬绑 `SimulationChamberBlockEntity`。改为接收 `Supplier<Long> demand` / `Supplier<Long> capacity` / `Supplier<Integer> rpm` / `Supplier<StressStarveCause> cause`，`FluidMekanicalFactoryScreen` 与 `SimulationChamberScreen` 各传一套 lambda。

**为什么不用两套类**：警告的纹理、UV、混合方式必须逐像素一致，复制一份只会让两边漂移。

### 9. 升级与存档

`SimulationChamberBlockEntity` 的 `getUpgradeData` / `parseUpgradeData` 增加 `parallel` 字段；`saveAdditional` / `loadAdditional` 写入同名 NBT。应力接口的状态（朝向）走方块状态，不需要额外 NBT。并联组关系不持久化，加载后由 BFS 重建。

## Risks / Trade-offs

**每 tick BFS 的开销** → 用 5 tick 限流、64 台上限、只穿行已加载区块；实测若卡顿，把限流放宽到 10 tick。

**锚点频繁切换导致加工进度抖动** → 选举加入坐标 tie-break；切换时成员不清空 `lane.progress`，只重算 `energyPerTick`。

**非锚点视觉上轴不转** → 接受；goggles 增加说明行，列为可选打磨项。

**控制器去轴化是 BREAKING** → README 写迁移步骤（拆一块结构方块换成应力接口）；gametest 覆盖"旧存档控制器旁轴失效"的行为断言。

**与 `add-extras-factory-tiers` 冲突** → 两者都改 `SimulationChamberBlockEntity` 的升级数据与 `StressDemand`。建议先落等级变更，或同批合并；本设计只新增字段，不重排现有字段顺序。

**无接口结构仍成形但不可运行，玩家可能误以为故障** → 警告文案明确写"缺少应力接口"，并在 goggles 中提示补接口。

## Migration Plan

1. 先落单方块并联（开关 + 组解析 + 锚点），此时多方块行为完全不变，可独立验证
2. 再落应力接口方块与 validator 改动，验证"无接口成形但不可运行"
3. 最后移除控制器轴耦合、切换渲染器与界面读数
4. 回滚：单方块并联与接口方块相互独立，可分别撤销；控制器去轴化需要连同渲染器与 README 一起回滚

## Open Questions

无。并联语义、接口形态、择优判据、数值口径与界面范围均已在撰写前定稿。