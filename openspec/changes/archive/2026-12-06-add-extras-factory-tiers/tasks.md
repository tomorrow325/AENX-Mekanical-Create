# Tasks

## 1. 等级收敛

- [x] 1.1 新增 `MekanicalFactoryTier` 枚举，承载并行路径 / 基础应力 / FE 倍率 / 单格上限四项数值并实现 Mekanism `Attribute`；枚举零 Mekanism-Extras 类型。验证：`./gradlew compileJava` 通过，枚举 `values()` 顺序与 spec「等级数值表」一致
- [x] 1.2 新增单元测试断言枚举九项数值与 spec 表格逐项相符（并行路径 1/3/5/7/9/11/13/15/17、应力 256…65536、上限 64/64/64/128/256/512/1024/2048/4096）。验证：`./gradlew test` 通过，任一项写错即失败
- [x] 1.3 收口 `SimulationChamberBlockEntity.getParallelProcessCount()`、`requiredStressSu()`、`getTierMultiplier()` 与 `StressDemand.baseSuForTier()` 四处等级读取，改为统一从 `MekanicalFactoryTier` 取值。验证：现有五级的并行数与应力读数与改动前逐项相同（对照改动前 `ultimate` = 9 路 / 4096 SU）

## 2. 应力输入面升级保留

- [x] 2.1 新增 `StressSocketState` 实现 Mekanism `AttributeState`，负责把 `SOCKET` 的值在 `copyStateData` 中搬运到目标方块状态，并参与 `fillBlockStateContainer`。验证：`./gradlew compileJava` 通过，且方块 `StateDefinition` 中 `socket` 属性仍只注册一次
- [x] 2.2 把新属性挂到 simulation 与 basic~ultimate 五级的 `Machine`/`BlockTypeTile` 构建链上。验证：gametest「升级保留已配置的输入面」通过——SOCKET=LEFT 的机器升级后仍为 LEFT
- [x] 2.3 gametest 覆盖 SOCKET=NONE 的升级保留。验证：SOCKET=NONE 的机器升级后仍为 NONE，不与任何面耦合

## 3. 单格上限

- [x] 3.1 新增输入槽子类，继承 `InputInventorySlot`，构造中置 `obeyStackLimit = false` 并传入等级上限。验证：gametest「高级别可超过原版堆叠」通过——ultimate 级单槽尝试放入 300 个同种物品后数量最多为 256，剩余物品不被截断
- [x] 3.2 新增输出槽子类，从 `BasicInventorySlot` 派生（`OutputInventorySlot` 构造为 private 不可继承），沿用不可插入 / 可抽出的谓词语义。验证：gametest 断言输出槽手动放入被拒绝、自动化抽出成功
- [x] 3.3 `SimulationChamberBlockEntity` 的输入输出槽构造改为按当前等级取上限，`INPUT_COUNT`/`OUTPUT_COUNT` 保持不变。验证：`./gradlew compileJava` 通过，且 basic 级单槽最多保留 64、infinite 级最多保留 4096
- [x] 3.4 验证超过 64 的堆叠可完整存档往返。验证：gametest 中写入 300 个后调用 `serializeNBT`/`deserializeNBT`，读回数量仍为 300

## 4. 输出预占修复

- [x] 4.1 把 `OutputReservation` 的输出模拟从 `ItemStackHandler` 换成 `StackedOutputCapacity`，保留现有的原子预占语义（失败的预占不改变状态）。验证：`./gradlew compileJava` 与现有 `SimulationChamberBlockEntity` 相关测试通过
- [x] 4.2 gametest「输出堆叠超过 64 仍继续加工」：输出槽预置 200 个同种产物且仍有原料时，机器继续加工并合并产物。验证：加工计数增加、进度不停止、不出现假性输出阻塞
- [x] 4.3 gametest「真正塞满时才停止」：输出数量达到等级上限且无其他可接受槽位时停止该路径且不消耗输入。验证：输入数量不变、该路径状态为输出阻塞

## 5. Extras 桥接与新等级注册

- [x] 5.1 新增 `ExtraTierBridge`，集中构造 `ExtraAttributeTier` 与 `ExtraAttributeUpgradeable` 并暴露「Ultimate 指向 Absolute」的挂载入口；类内可引用 Extras 类型，但仅在 `ModList.get().isLoaded("mekanism_extras")` 为真时被首个触碰。验证：`./gradlew compileJava` 通过
- [x] 5.2 `ModBlocks` 新增四个等级的条件注册（方块、`BlockTypeTile`、`ItemBlockTooltip`），缺席时字段为 null。验证：编译通过；Extras 在场时四个方块出现在创造模式物品栏
- [x] 5.3 `ModBlockEntities` 新增四个方块实体类型，`ModMenus` 复用现有 `SIMULATION_CHAMBER` 容器类型，`ModItems` 创造栏列表加入四个方块。验证：放置四个新方块并打开界面成功
- [x] 5.4 给 Ultimate 挂 `ExtraAttributeUpgradeable → absolute`，给四个新等级挂 `ExtraAttributeTier` 与指向下一级的 `ExtraAttributeUpgradeable`。验证：gametest「升级保留全部内容」在 ultimate→absolute→supreme→cosmic→infinite 全链通过；Extras 缺席时该 gametest 记录 SKIPPED 并 succeed
- [x] 5.5 四处 null 守卫：`ModItems` 创造栏、`MekanicalCreateJeiPlugin.factoryStacks()`、`ClientRenderers` 渲染器注册、gametest 等级列表。验证：临时以未加载 Extras 的环境启动 dev 客户端不出现 NPE

## 6. 资源与本地化

- [x] 6.1 四个新等级各新增 blockstate（含 `socket` 与 `facing` 变体）、block model（`front_led` 引 `mekanism_extras:block/factory/front_led/<tier>`）、item model。验证：`./gradlew validateBlockDrops` 通过，游戏内四个方块有正确模型与贴图
- [x] 6.2 四个方块新增 loot table 并加入 `minecraft:mineable/pickaxe` 标签。验证：`./gradlew validateBlockDrops` 通过；创造模式破坏方块正常掉落对应物品
- [x] 6.3 `zh_cn` 与 `en_us` 新增四个方块的 `block.*` 与 `container.*` 条目（绝对 / 至尊 / 寰宇支配 / 悖论无限通用动力工厂）。验证：游戏内方块名与容器标题均显示中文，无缺失键回退为 ID

## 7. 集成验证

- [x] 7.1 新增 gametest「连续升级不累积损失」：沿 ultimate→infinite 连续升级四次，每步断言仓库、能量、升级数量与该步升级前一致。验证：`./gradlew runGameTestServer` 该测试通过
- [x] 7.2 全量 `./gradlew build` 通过（含 `validateBlockDrops`、`test`），`build/libs/` 产出 jar。验证：构建无警告级错误、jar 存在
- [x] 7.3 游戏内人工核对：四个新等级的模型配色与同屏 Extras 工厂一致、并行读数分母为新等级数值、应力读数与单格上限符合 spec 表格。验证：截图对照无错位、无缺失贴图

## 8. 文档

- [x] 8.1 README 新增等级表（九级数值：并行 / 应力 / FE / 单格上限），并说明新增四级依赖 Mekanism-Extras。验证：文档数值与 `MekanicalFactoryTier` 枚举逐项一致
- [x] 8.2 README 存档兼容章节新增一条：卸载 Mekanism-Extras 后新等级方块失去注册 ID、存档中对应机器消失。验证：该说明与 gametest/spec「卸载可选依赖后的存档状态」表述一致
- [x] 8.3 README 应力章节更新：应力阶梯扩展到 65536 SU，并说明升级不再重置应力输入面。验证：文档描述与游戏内实际行为一致

## Workflow follow-up

- 按项目评审要求归档本 change（`/opsx:archive`）。
- 归档后核验 `openspec/specs/mekanical-factory-tiers/spec.md` 已新建，且 `machine-stress-socket` 的「默认值与存档兼容」已被 MODIFIED 内容替换。
