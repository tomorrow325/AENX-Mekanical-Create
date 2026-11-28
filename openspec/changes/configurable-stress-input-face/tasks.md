# Tasks

## 1. SOCKET 方块状态与耦合改造

- [x] 1.1 `BlockMekanicalMachine` 注册 `SOCKET` 属性（NONE/BACK/LEFT/RIGHT/TOP/BOTTOM，默认 RIGHT）并加入 `createBlockStateDefinition`；验证：`./gradlew compileJava` 通过，且该方块状态组合数 = 24（FACING 4 × SOCKET 6）
- [x] 1.2 `shaftFace`/`hasShaftTowards`/`getRotationAxis` 改为从 `SOCKET` 推导（相对面→绝对面换算含 TOP/BOTTOM；NONE 时 `shaftFace` 返回 null），`hasOppositeShaft()` 覆写为 false；验证：编译通过，且 `MekanicalFactoryController` 路径零改动（接口默认值未被触碰）
- [x] 1.3 `MachineShaft.updateBlockState` 适配 `SOCKET` 变化（含切换到 NONE 的脱离路径，复用既有 detachKinetics/removeSource）；验证：游戏内切换面后轴连接立即跟随（runClient 手测）

## 2. 传动配置界面

- [x] 2.1 新建传动配置 Menu 与 Screen（`GuiMekanism` 底板）：六面网格单选（正面锁定图标）+ 需求/容量/转速三读数，模式沿用被删除接口界面的 DataSlot 同步方式；验证：runClient 从机器打开界面且渲染正常
- [x] 2.2 服务端点选处理：校验并拒绝正面、`setBlock` 写入新 `SOCKET`（flags 3|2 避免观察者误触发）；验证：游戏内点选后 `SOCKET` 状态与轴连接同步变化，正面点击无效果
- [x] 2.3 4 级厂主 GUI 增加"传动配置"入口按钮；验证：从基础/高级/精英/终极厂主 GUI 均可打开
- [x] 2.4 新增界面语言条目（zh_cn/en_us：面名称、锁定提示、读数标签）；验证：游戏内两种语言文案正确

## 3. 应力不足警告

- [x] 3.1 `SimulationChamberBlockEntity` 新增 `stressStarved` 状态（有工作需求 && `!shaft.canRun()`）并以 `SyncableBoolean` 同步，与 `energyStarved` 同模式；验证：编译通过且容器同步字段注册完整
- [x] 3.2 机器 Screen 自绘警告条（区分未耦合/网络未转动/网络过载三种文案，样式对齐"没有电力"警告）；验证：游戏内拔轴出现警告、重新耦合且网络转动后警告消失

## 4. 渲染适配

- [x] 4.1 `MachineShaftHubRenderer` 按 `SOCKET` 渲染单个 hub（NONE 时不渲染，移除对面分支）；验证：游戏内 5 个可选面逐一切换，hub 视觉与旋转动画正确

## 5. 移除独立接口方块

- [x] 5.1 删除 `ModStress`、`FactoryStressPortBlock(Entity)`、`MekanicalStressInterfaceMenu`、`StressInterfaceScreen`、`StressInterfaceRenderer`、`ModMenus.STRESS_INTERFACE` 及 `ClientRenderers`/`MekanicalCreateClient`/创造标签页中的注册引用与 `stress_interface.*` 语言键；验证：`grep -r "FactoryStressPort\|StressInterface\|ModStress\|STRESS_INTERFACE" src/` 无残留引用，`./gradlew compileJava` 通过
- [x] 5.2 全量清理后 `./gradlew runClient` 启动至主菜单无报错；验证：日志无 MissingMapping/注册缺失

## 6. 游戏测试

- [x] 6.1 新增 gametest（沿用 `FactoryUpgradeGameTests` 风格）：左面耦合传动、右面不可连接、左→下切面重传播、切 NONE 后脱离、`stressStarved` 翻转；验证：`./gradlew runGameTestServer` 全部通过

## 7. 集成验证

- [x] 7.1 `./gradlew build` 全量通过（含 validateBlockDrops）；验证：`build/libs/` 产出 jar
- [x] 7.2 README 补充"应力输入面配置"用法说明（含正面锁定与单面语义）；验证：文档与游戏行为一致

## Workflow follow-up

- 按项目评审要求归档本 change（`/opsx:archive`）。
- 归档后核验主规格 `openspec/specs/machine-stress-socket/spec.md` 生成正确。
