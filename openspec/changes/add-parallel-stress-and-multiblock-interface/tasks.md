# Tasks

## 1. 并联开关（单方块）

- [x] 1.1 在 `SimulationChamberBlockEntity` 增加 `parallel` 布尔字段，写入 `saveAdditional` / `loadAdditional`，并扩展 `SimulationChamberUpgradeData` 与 `getUpgradeData` / `parseUpgradeData` 使升级与拆装重建后保留。验证：gametest 中设为开启后升级到下一级，新机器的并联状态仍为开启
- [x] 1.2 新增 `network/SetStressParallelPayload`（`BlockPos` + `boolean`），在 `MekanicalCreate` 的 `playToServer` 注册，服务端校验距离与方块类型后写字段；沿用 `SetStressSocketPayload` 的距离上限与 `enqueueWork` 结构。验证：`./gradlew compileJava` 通过；游戏内点击按钮后服务端日志读数与客户端一致
- [x] 1.3 在 `BlockMekanicalMachine` 或方块实体增加并联状态的客户端可读入口（容器同步或方块实体更新标签），使界面在切页后不丢失状态。验证：打开界面、切到原生页再切回传动页，开关外观不变
- [x] 1.4 语言条目（zh_cn、en_us）新增并联开关的按钮提示与状态条文案。验证：游戏内悬停按钮与查看状态条均显示中文，无缺失键回退为 ID

## 2. 并联组解析与锚点选举

- [x] 2.1 新增 `content/ParallelStressGroup`：从给定坐标 BFS，只穿行"通用动力工厂方块 + 并联开启"的相邻方块，上限 64 台，跳过未加载区块，返回成员集合与组内候选源。验证：单元测试或 gametest 断言三台连成一列时成员数为 3、中间关闭开关时两侧各为 1
- [x] 2.2 新增 `content/StressSourceElection`：输入候选源列表，按 `|RPM| → 网络容量 → 坐标` 排序返回唯一胜者；单方块与多方块共用。验证：单元测试覆盖"转速不同""转速相同容量不同""两者都相同"三种输入，断言胜者固定
- [x] 2.3 在 `MachineShaft` 增加组模式下的上报入口：锚点上报 `groupDemand()`，非锚点上报告 0；`canRun` 与 `workRate` 改读锚点网络状态。验证：gametest 中两台成组机器先只给锚点贴轴，断言两台 `canRun` 均为真、网络应力等于两台需求之和
- [x] 2.4 在 `SimulationChamberBlockEntity` 的 `onUpdateServer` 中接入组解析与选举（5 tick 限流），把成员需求汇总到锚点、非锚点清零，并在锚点变化时触发重传播。验证：gametest 中断开锚点轴后，另一成员接管，网络应力不出现两份重复计费
- [x] 2.5 非锚点沿用锚点转速与效率：`processLanes` 的 `workRate` 取锚点 `shaft.workRate()`。验证：gametest 中锚点接 64 RPM、非锚点未贴轴，断言非锚点进度按 64 RPM 推进
- [x] 2.6 组内应力不足时全组同因停工：`stressStarveCause` 在非锚点上取锚点同值。验证：gametest 中网络停转后断言两台均 `isStressStarved()` 且成因一致

## 3. 传动配置页并联按钮

- [x] 3.1 在 `GuiSideConfigurationMixin` 的应力页隐藏原生 `ejectButton`，在同坐标（`x+136, y+6, 14`）新建并联开关按钮，复用 `auto_eject` 贴图与 `TooltipToggleButton`，点击发送 `SetStressParallelPayload`。验证：游戏内应力页按钮可点、点击后状态与贴图切换
- [x] 3.2 应力页顶部状态条由固定"无法弹出"改为并联状态（开启/关闭 + 组内成员数）；非应力页保持原生状态条。验证：游戏内切换页面时状态条文案正确，位置与原生逐像素一致
- [x] 3.3 应力页读数（需求/容量/转速）在非锚点上补充"组内需求"一行，并在组内无网络时给出对应警告。验证：游戏内两台成组机器分别打开界面，读数一致且非锚点显示整组需求
- [x] 3.4 gametest 覆盖并联开关的持久化与切断连通：三台成列、中间关闭后两侧组需求各自独立。验证：`./gradlew runGameTestServer` 该测试通过

## 4. 应力接口方块

- [x] 4.1 新增 `BlockMekanicalStressInterface`（`FACING` 水平四向、实现 `KineticMachineBlock`）与 `MekanicalStressInterfaceBlockEntity`（持 `MachineShaft`）。验证：`./gradlew compileJava` 通过；gametest 中给接口贴轴后 `shaft().canRun()` 为真
- [x] 4.2 在 `ModBlocks`、`ModBlockEntities`、`ModItems`、`ClientRenderers` 注册方块、方块实体、创造栏条目与轴座渲染器。验证：游戏内可在创造栏找到并放置应力接口，贴轴后轴座与旋转正常渲染
- [x] 4.3 新增 blockstate / block model / item model / loot table / pickaxe tag / 配方与 zh_cn+en_us 语言条目。验证：`./gradlew validateBlockDrops` 通过；游戏内破坏掉落自身、配方可在 JEI 查到
- [x] 4.4 接口外观与普通结构方块可区分（如前脸加轴孔或色差）。验证：游戏内截图对照结构方块可肉眼分辨

## 5. 多方块校验与供能

- [x] 5.1 `MekanicalFactoryValidator` 将应力接口识别为 `CasingType.VALVE` 并收集其位置；`postcheck` 在缺少接口时不再 `fail`，改为记录"无接口"并返回 `SUCCESS`。验证：gametest 中无接口的完整结构仍成形，且 `getMultiblock().isFormed()` 为真
- [x] 5.2 `MekanicalFactoryMultiblockData` 增加 `hasStressInterface()` 与接口位点集合；`requiredStressSu()` 在无接口时返回 0 并由 tick 走"应力门槛不满足"分支。验证：gametest 中无接口结构有输入时不加工、不消耗输入
- [x] 5.3 多接口择优：接口集合经 `StressSourceElection` 选唯一胜者上报需求，其余接口 `setDemand(0)`。验证：gametest 中两个接口分别接 16 RPM 与 64 RPM 网络，断言网络应力只记一份且来自 64 RPM 接口
- [x] 5.4 接口作为结构成员时需求仍按体积计费，不因接口增减。验证：gametest 中 27 块结构（含 1 个应力接口）上报 6912 SU

## 6. 控制器去轴化

- [x] 6.1 `BlockMekanicalFactoryController` 移除 `implements KineticMachineBlock`；`MekanicalFactoryControllerBlockEntity` 移除 `KineticMachine`、`shaft` 与全部轴生命周期调用。验证：`./gradlew compileJava` 通过；`ClientRenderers` 无残留控制器渲染器注册
- [x] 6.2 `ClientRenderers` 把控制器渲染器替换为应力接口渲染器；`ModBlocks` 控制器不再声明任何与轴相关的属性。验证：游戏内控制器朝向面无轴座、贴轴被拒绝
- [x] 6.3 gametest 断言控制器面贴轴不产生连接、也不出现放置预览。验证：`./gradlew runGameTestServer` 该测试通过

## 7. 多方块应力界面

- [x] 7.1 `StressWarningElement` 改为接收需求/容量/转速/成因的 supplier，`SimulationChamberScreen` 与 `FluidMekanicalFactoryScreen` 各传一套。验证：`./gradlew compileJava` 通过，单方块警告外观与改动前逐像素一致
- [x] 7.2 `FluidMekanicalFactoryScreen` 在能量页签 tooltip 中增加需求/容量/转速三行，进度条区域叠加应力警告。验证：游戏内已/未接网两种状态读数正确，警告悬停文案正确
- [x] 7.3 `MekanicalFactoryMultiblockData` 增加 `@ContainerSync` 的需求/容量/转速/成因字段并在 tick 中赋值。验证：游戏内打开多方块界面读数持续更新，不出现客户端取到旧值
- [x] 7.4 `StressStarveCause` 增加 `NO_INTERFACE`（缺少应力接口），语言条目补齐 zh_cn 与 en_us。验证：无接口结构有输入时界面显示缺少应力接口警告
- [x] 7.5 gametest 覆盖三类成因：无接口、接口未接网、网络停转。验证：`./gradlew runGameTestServer` 三条断言各自通过

## 8. 集成验证

- [x] 8.1 全量 `./gradlew build` 通过（含 `validateBlockDrops`、`test`），`build/libs/` 产出 jar
- [x] 8.2 gametest 全量通过：既有 16 条 + 本次新增并联、接口、控制器去轴化用例
- [ ] 8.3 游戏内人工核对：三台成组机器只贴一根轴即可全部加工；多方块装上接口后恢复加工；控制器面贴轴被拒绝
- [x] 8.4 README 新增并联与多方块应力章节，写清控制器去轴化是 BREAKING 与迁移步骤

## Workflow follow-up

- 审查通过后归档本变更，并确认归档后的 `machine-stress-socket` 已替换为并联开关要求
- 与 `add-extras-factory-tiers` 的升级数据改动合并前，核对 `SimulationChamberUpgradeData` 字段未冲突