# Design

## Context

见 `proposal.md` — Why。

当前实现的三个既有约束决定了本设计的形状：

1. **等级数值分散在三处独立分支**。`SimulationChamberBlockEntity.getParallelProcessCount()` 与 `requiredStressSu()` 各自通过 `Attribute.getTier(holder, FactoryTier.class)` 取等级，`getTierMultiplier()` 再对 `BaseTier` 做一次 switch，`StressDemand.baseSuForTier()` 还有第四处阶梯。新增等级若只改其中一处，其余路径会静默回落到 1 路 / 256 SU。
2. **Mekanism-Extras 的工厂等级不是 Mekanism 的 `ITier`**。`ExtraFactoryTier` 只实现 `IAdvancedTier`，没有 `getBaseTier()`，因此不能复用 `AttributeTier<FactoryTier>` 那套原生取法。
3. **槽位的堆叠上限由 `BasicInventorySlot.getLimit()` 决定**：`obeyStackLimit` 为真时取 `min(limit, stack.getMaxStackSize())`，即最多 64；为假时直接取 `limit`。该字段是 `protected` 且无 setter。

## Goals / Non-Goals

**Goals:**

- 新增四个等级，数值与现有四级同构、沿同一曲线续推
- 把等级收敛为单一事实来源，消除三处分支各自扩展的维护负担
- 单格上限随等级提升到 4096，同时保证超过 64 时的加工判定正确
- 等级升级不丢失仓库内容，也不丢失玩家已配置的应力输入面
- Extras 缺席时模组完整可用，不出现类加载失败

**Non-Goals:**

- 不改变槽位数量（沿用 16 输入 / 4 输出），因此不触碰 `SimulationChamberUpgradeData` 的尺寸校验
- 不为新增等级自产安装器物品、合成配方或 LED 贴图
- 不扩展流体通用动力工厂与多方块控制器的等级
- 不引入对 Mekanism 内部结构的 accesstransformer
- 不处理"读档时超过当前等级上限"的堆叠（见 Risks）

## Decisions

### 1. 等级收敛为自有枚举 `MekanicalFactoryTier`，兼作 `Attribute`

新增枚举，每项承载四个数值（并行路径、基础应力、FE 倍率、单格上限），并实现 `mekanism.common.block.attribute.Attribute`，通过 `.with(...)` 挂在各级 `Machine`/`BlockTypeTile` 上，读取方式与 Mekanism 原生属性一致。

**为什么不用 `AttributeTier<FactoryTier>` 继续扩展**：`ExtraFactoryTier` 不是 `ITier`，无法放进同一个泛型；若勉强伪造 `BaseTier`（例如把四级都映射到 `CREATIVE`），Mekanism 的能量颜色、安装器判定与配置界面会读到错误等级。

**为什么不用 `record` 直挂**：枚举提供 `values()` 遍历与 `switch` 穷举，编辑器能在新增等级时提示未覆盖分支；`record` 会悄悄接受缺项。

**为什么不改 `AttributeState`/`ITier` 体系**：那是 Mekanism 的内部契约，改动会波及所有读取方。

**代价**：需要在 `MekanicalFactoryTier` 与 `FactoryTier`/`AdvancedTier` 之间做一次显式映射（用于安装器判定与原生展示），但这层映射集中在一处，比四处散落的 switch 更容易维护。

### 2. Extras 相关类型全部关进桥接类，由 `ModList` 守卫

`MekanicalFactoryTier` 枚举本身**零 Extras 类型**，只存纯数值与一个可空的等级名标识。所有 `AdvancedTier`、`ExtraAttributeTier`、`ExtraAttributeUpgradeable` 的构造与查询放进独立的 `ExtraTierBridge`，仅在 `ModList.get().isLoaded("mekanism_extras")` 为真时首次触碰。

**为什么不用反射**：`compileOnly` 依赖已就绪，反射只是把编译期错误推迟到运行时，且丢失类型安全。

**为什么不让枚举直接持 `AdvancedTier`**：枚举在 `ModBlocks` 静态初始化期间就会被首次引用；若它含 Extras 类型，缺席时会在类初始化阶段抛 `NoClassDefFoundError`，而该错误无法被 `ModList` 检查拦下。

**代价**：`ModBlocks` 的四个新字段在缺席时为 `null`，所有消费方（创造栏、JEI 列表、渲染器注册、gametest）都需要空值守卫。

### 3. 注册时机与升级链复用 Extras 的安装器

四个新等级方块在 `ModBlocks` 中以条件注册方式创建：仅在 Extras 在场时注册方块、方块实体类型与容器类型。升级链通过给方块挂 `ExtraAttributeUpgradeable`（指向下一级）与 `ExtraAttributeTier`（持有自身等级）实现，Ultimate 也需补挂 `ExtraAttributeUpgradeable → absolute` 才能成为链条起点。

**为什么可行**：`ItemExtraTierInstaller.useOn` 的判定是三元组——方块有 `ExtraAttributeUpgradeable`、`ExtraAttribute.getAdvancedTier(block) == installer.fromTier`、方块实体实现 `ITierUpgradable`。绝对安装器的 `fromTier` 为 `null`，而现有 Ultimate 方块没有 `ExtraAttributeTier`，其 `getAdvancedTier` 同样返回 `null`，因此判定成立。`SimulationChamberBlockEntity` 已实现 `ITierUpgradable` 的 `getUpgradeData`/`parseUpgradeData`，仓库保留由既有实现承接。

**为什么不自产安装器**：Extras 的安装器已带配方与本地化，自产会造成两套可交互路径，且需同步其合金与电路 tag。

**代价**：这四个等级强绑定于可选依赖，卸载后存档中的机器消失（见 Risks）。

### 4. 单格上限通过派生子类实现，`obeyStackLimit` 置 false

输入槽继承 `InputInventorySlot`（其构造为 `protected`，可继承），在构造中把 `obeyStackLimit` 置 `false` 并传入等级上限。输出槽因 `OutputInventorySlot` 的构造是 `private`、无法继承，改为从 `BasicInventorySlot` 派生一个输出变体，沿用其"不可插入、可抽出"的谓词语义。

**为什么不用 accesstransformer**：AT 会把对 Mekanism 内部字段的访问变成编译期硬依赖，Mekanism 小版本调整字段即可导致加载失败。

**为什么不用 Mixin 改 `getLimit`**：会作用于所有 `BasicInventorySlot`，波及 Mekanism 自身全部机器的堆叠行为。

**代价**：输出的可插入判定需要与 Mekanism 原生 `OutputInventorySlot` 保持行为一致，需逐条核对（可插入为否、可抽出为是、自动化类型区分）。

### 5. 存档编码沿用 Mekanism 的超大堆叠路径

不新增序列化逻辑。`BasicInventorySlot.serializeNBT` 已在调用 `SerializerHelper.saveOversized`，其 `OVERSIZED_ITEM_CODEC` 绕开了 `ItemStack.CODEC` 的 `intRange(1, 99)` 限制；`deserializeNBT` 走 `setStackUnchecked`，不做上限校验。

**为什么关键**：`ItemStack.validateStrict` 在数量大于 `getMaxStackSize()` 时返回 error，但它只在严格 codec 与 `validatedStreamCodec` 上生效，与存档路径无关。Mekanism 自己的箱子（`BinTier` 上限到 `Integer.MAX_VALUE`）正是靠这条路走的。

**结论**：单格上限提高到 4096 不需要任何格式迁移。

### 6. 输出预占改用 `StackedOutputCapacity`

`OutputReservation` 当前用 `new ItemStackHandler(OUTPUT_COUNT)` 做"能否放下"的模拟，而 `ItemStackHandler.getStackLimit` 实现为 `min(slotLimit, stack.getMaxStackSize())`，必定截断到 64。单格上限提升后，输出槽堆到 64 以上时预占会恒返回 false，表现为机器有料却不加工。

改用项目内已有的 `StackedOutputCapacity`——它本就是为大堆叠设计的固定尺寸容量模型，`SimulationRecipeResolver` 已在使用，不按 64 截断。

**为什么不覆写 `getStackLimit` 子类**：需要在 `insertItemStacked` 的每条内部分支上逐一确认没有其他 64 截断点，且 `ItemHandlerHelper` 的其他调用路径仍会走默认实现。

**为什么不把产物拆成多个 `ItemStack`**：4 个输出槽会被碎片占满，预占结果与真实可容纳量不符，问题被掩盖而非解决。

### 7. 应力输入面通过自定义 `AttributeState` 参与状态搬运

`BlockStateHelper.copyStateData` 只搬运实现了 `AttributeState` 的属性。`SOCKET` 是裸 `EnumProperty`，因此升级时丢失。新增一个 `AttributeState` 实现（负责 `copyStateData` 与 `fillBlockStateContainer`），挂到所有等级方块上。

**为什么不用 Mixin 改 `copyStateData`**：该方法是 Mekanism 全部机器升级的公共路径，注入会影响无关机器。

**为什么不在安装器前后手工搬运 NBT**：两条安装器路径（Mekanism 原生 `ItemTierInstaller` 与 Extras 的 `ItemExtraTierInstaller`）需要各接一次，且拆除重建路径无法覆盖。

**代价**：`AttributeState` 同时承担状态注册职责，需确认新属性与既有 `facing`/`active` 属性在 `StateDefinition` 中不冲突。

## Risks / Trade-offs

**卸载 Extras 后新等级机器消失** → 已作为明确取舍接受；README 的存档兼容章节记录该行为，并在 `neoforge.mods.toml` 中把依赖声明为 optional，避免玩家在不知情下加载。

**输出子类与 Mekanism 原生 `OutputInventorySlot` 行为不一致** → 实施时逐条比对可插入/可抽出谓词与 `AutomationType` 分支；gametest 覆盖"输出槽不可手动放入、可被自动化抽出"。

**升级链依赖 Extras 内部判定细节（`fromTier == null` 的三元组比较）** → 该细节在 1.4.2 上已用字节码确认；在 `design.md` 与桥接类注释中留痕，并在 gametest 中以实际升级行为而非内部字段做断言，使版本变化时测试先失败。

**读档时超过当前等级上限的堆叠** → 本设计选择保留不截断（`deserializeNBT` 走 `setStackUnchecked`）。理论上不存在超限存档，因为历史最高上限为 64；若第三方附属写入超大堆叠，行为是原样保留而非丢弃。此取舍优先保护数据完整性。

**单格上限提升后输入侧也放开** → 输入与输出同限是有意为之（见 spec "单格物品上限按等级生效"）；副作用是高级别机器可单槽堆放 4096 个原料，改变了"输入格数是吞吐约束"的旧假设。若实测导致配方取料逻辑出现性能问题，可在后续变更中单独收窄输入侧。

**`ModBlocks` 新字段为 null 的传播面** → 创造栏、JEI、渲染器注册、gametest 四处需显式守卫；遗漏会导致缺席环境下 NPE。以"缺席环境下启动一次 dev 客户端"作为人工验证项。

## Migration Plan

1. 先落地等级收敛与 SOCKET/预占两个修复，此时行为对现有五级不变，可作为独立验证点
2. 再落地单格上限，验证超过 64 的堆叠在存档往返与加工判定上均正确
3. 最后加入四个新等级与 Extras 桥接
4. 回滚策略：新增等级为纯增量，移除时只需撤销 `ModBlocks`/`ModBlockEntities`/资源与桥接类；两个修复（SOCKET、预占）可独立保留，不依赖新等级

## Open Questions

无。等级数值、注册条件、升级路径、上限实现、读档策略与测试粒度均已在撰写前定稿。
