# Design

## Context

参见 proposal.md - Why。技术现状与约束：

- 应力页通过 `@Mixin(GuiSideConfiguration.class)` 的 `aenx$init` 在原生窗口构造末尾追加控件：一个自定义页签 `GuiStressTypeTab`、5 个 `GuiStressFaceButton`（`BasicColorButton` 子类）、一个 `clear_sides` 复用按钮；页签切换由鸭子接口 `StressPageAware.aenx$setStressPage(boolean)` 完成，实现方式是对原生控件逐个设置 `visible`。
- 原生窗口的可见性只有两处来源：构造期与 `GuiConfigTypeTab.onClick` 调用的 `updateTabs()`，其规则是 `tab.visible = currentType != tab.getTransmissionType()`；`updateTabs()` 同时设置 `ejectButton.active` 与各 `SideDataButton.active`，但**从不设置 `visible`**。我们的应力页入口只调 `setStressPage(true)`，因此原生"当前类型页签"会一直是隐藏状态。
- 原生布局常量（156x135 窗口内相对坐标）：`GuiInnerScreen` (38,25,80x12)、`ejectButton` (136,6,14x14)、`clear_sides` (136,95,14x14)、六面按钮 TOP(67,46) / BOTTOM(67,92) / FRONT(67,69) / BACK(44,92) / LEFT(44,69) / RIGHT(90,69)，尺寸 22x22；页签布点 `x + (i<4 ? -26 : 156)`、`y + 2 + 28*(i%4)`；副标题 `MekanismLang.SLOTS` 画在 y+120。
- 原生"面"的颜色来自 `DataType.getColor()`，`DataType.NONE` 使用 `EnumColor.GRAY`；`BasicColorButton` 会对颜色做 HSV 提亮后绘制，选中状态仅靠颜色表达，无描边。
- Mekanism 的"没有电力"警告由两部分构成：被 `ISupportsWarning.warning(...)` 绑定的元素叠加 `GuiElement.WARNING_TEXTURE`（`DST_COLOR` 混合），以及左侧 `GuiWarningTab` 的提示列表。`WarningType` 是 Mekanism 枚举，无法注入新类型，`WarningTracker` 的提示列表也只读枚举驱动。
- 机器方块实体已同步 `syncedStressDemand` / `syncedStressSupply` / `stressStarved`（`SyncableLong`/`SyncableBoolean`），但无任何 UI 读取；转速未同步，`MachineShaft` 是挂在 Mekanism 方块实体内部的 `KineticBlockEntity` 实例，不在关卡方块实体表内，客户端拿不到其 `getSpeed()`。
- `TileComponentConfig.setupInputConfig` 会把对应 `ConfigInfo` 置为 `canEject=false`，这就是原生顶部状态条在能源页显示"无法弹出"的原因。
- `GuiMekanism.addWindow` / `removeWindow` 维护窗口 LRU；`GuiWindow.close()` 会遍历子元素 `onWindowClose`，不销毁子元素，重开窗口会重新构造 `GuiSideConfiguration`。

## Goals / Non-Goals

**Goals:**

- 应力页与原生侧配置页在**控件集合、坐标、尺寸、颜色语义、tooltip 结构、页签间距**上逐项一致，不再出现空白缺口
- 页签可见性收敛为单一出口，使"进入/离开应力页"与"切换原生类型"共用同一套计算，消除"必须先点别的页签才恢复"
- 三读数在主界面能量页签悬停提示中呈现；应力不足警告以原生警告视觉呈现
- 所有 UI 行为改动均为纯客户端，不改耦合、持久化、网络重传播

**Non-Goals:**

- 不修改 `WarningType` 枚举，不为应力新增 Mekanism 原生警告类型
- 不改变 `SOCKET` 属性、`hasShaftTowards`、`hasOppositeShaft`、`MachineShaft.updateBlockState` 的任何逻辑
- 不为流体通用动力工厂与多方块控制器加入应力页或读数
- 不新增任何纹理资源（沿用原生 `inner_screen.png`、`clear_sides.png`、`auto_eject.png`、`warning.png`）

## Decisions

**D1：页签可见性收敛到 `aenx$refreshTabs()` 单一出口，而不是继续在 `setStressPage` 里逐个写 `visible`。**

新增 `@Unique aenx$refreshTabs()`，按"应力页是否为当前页"分支计算：

- 应力页激活：`configTabs` 全部 `visible = true`，`aenx$stressTab.visible = false`
- 应力页未激活：`configTabs` 按原生规则 `visible = currentType != tab.getTransmissionType()`，`aenx$stressTab.visible = true`

`aenx$setStressPage(boolean)` 只改状态位与面网格/状态条/弹出按钮，然后调用 `aenx$refreshTabs()`。`setCurrentType` 的 TAIL 注入继续负责"离开应力页"，但改为调用 `aenx$setStressPage(false)`（其内部完成刷新）。

备选：在应力页签 `onClick` 里补一次 `updateTabs()`——被否，因为 `updateTabs()` 会把"应力页签"当作不存在，且它只按 `currentType` 计算，无法表达"当前页是应力页、所有类型页签都应可见"。

**D2：原生类型页签在应力页保持可见，是"还原原生当前页页签消失规则"的必要例外。**

原生规则是"当前页签消失"，应力页把"当前页"从类型页签接管，此时没有哪个类型是当前页，所以类型页签全显；应力页签自身承担"当前页"角色并隐藏。返回类型页后规则照旧。

**D3：六面网格恢复为六格，正面格作为"可点但拒绝"的锁定格。**

`GuiStressFaceButton` 增加 `locked` 构造参数（`RelativeSide.FRONT`）：

- 颜色：未选 = `EnumColor.GRAY`（与 `DataType.NONE` 一致），选中 = `EnumColor.YELLOW`（与 `DataType.EXTRA` 一致），正面锁定 = `EnumColor.DARK_GRAY` 以示区别
- 点击：`locked` 时返回 `true`（吞掉点击、播放原生点击音），但**不发送** `SetStressSocketPayload`
- 绘制：去掉额外的 `renderOutline`，选中只靠颜色表达，与原生一致
- tooltip：三行结构——面名、状态（未选/已选/正面锁定）、相邻方块名（存在时）
- 相邻方块图标：改用 `getCloneItemStack(new BlockHitResult(...), level, pos, Minecraft.getInstance().player)`，与原生 `SideDataButton` 同源

备选：正面格保持删除（`ec2ce9c` 的做法）——被否，用户在本次变更中明确要求"可点但拒绝"。

**D4：顶部状态条由"隐藏"改为"显示原生无法弹出条"。**

应力页不适用自动弹出。保留原生 `GuiInnerScreen` 但隐藏，另建一个同类实例放在完全相同的坐标 `(x+38, y+25, 80x12)`，内容固定为 `MekanismLang.NO_EJECT.translate()`，tooltip 为 `MekanismLang.CANT_EJECT_TOOLTIP`，仅在应力页可见。这样纹理、字体缩放、滚动行为与原生逐像素一致。

**D5：自动弹出按钮保留可见但灰化。**

应力页激活时 `ejectButton.visible = true`、`ejectButton.active = false`；离开应力页时调用原生 `updateTabs()`（public）恢复 `active = config.canEject()`。不隐藏按钮，避免与原生页产生布局缺口。

**D6：副标题用 `ModifyExpressionValue` 换成"传动"，不铺底遮挡。**

原生 `renderForeground` 用 `MekanismLang.SLOTS.translate()`（无参重载）画副标题。新增一个 `@ModifyExpressionValue`，目标描述符为无参 `translate()Lnet/minecraft/network/chat/MutableComponent;`，应力页时替换为 `gui.aenx_mekanical_create.stress_config.subtitle`。既有标题注入的目标是**有参**重载 `translate([Ljava/lang/Object;)`，两者描述符不同，互不影响。

备选：沿用 `graphics.fill` 铺底 + 自绘文字——被否，铺底色块在窗口渐变底上会被看出来，且与既有"标题注入改为 ModifyExpressionValue"的修复方向不一致。

**D7：应力页签改用原生布点公式（紧凑接排）。**

由 `y + 2 + 28*((index+1) % 4)` 改为 `y + 2 + 28*(index % 4)`，列判定由 `(index+1) < 4` 改为 `index < 4`，其中 `index = configTabs.size()`。与原生 `updateTabs` 的布点公式同构，消除 y+58 的空洞。

**D8：三读数搬到主界面能量页签的悬停提示。**

`SimulationChamberScreen` 中把 `new GuiEnergyTab(this, tile.getEnergyContainer(), tile::getActive)` 换成 `new GuiEnergyTab(this, IInfoHandler)` 构造函数，自行拼装提示行：`MekanismLang.USING`（活动时取 `getEnergyPerTick()`，否则 0）、`MekanismLang.NEEDED`（`getNeeded()`），再追加应力需求、网络容量、转速三行。这样与能量信息同处一个 tooltip，不新增控件、不占版面。

备选：另建一个应力信息页签——被否，会产生第二个页签并占用边缘空间，与"不新增控件"相悖。

**D9：新增 `syncedStressRpm` 同步字段供客户端读转速。**

`SimulationChamberBlockEntity` 增加 `int syncedStressRpm`，在服务端每 tick 由 `shaft.getSpeed()` 取绝对值四舍五入写入，用 `SyncableInt` 同步（与既有 demand/supply 同模式）。客户端 `clientStressRpm()` 读取。未耦合时服务端写入 0，因此"未耦合显示零"由数据自然满足。

备选：客户端直接读 `shaft`——被否，`MachineShaft` 不在关卡方块实体表内，客户端实例不存在。

**D10：应力不足警告自绘，但复用原生警告纹理与混合方式。**

`WarningType` 无法扩展，因此在 `SimulationChamberScreen` 内新增一个覆盖进度条区域的 `GuiElement`：`tile.isStressStarved()` 为真时按 `GuiInsetElement.draw` 相同的方式（`RenderSystem.blendFunc(SRC=DST_COLOR, DST=ZERO)` + `blit(WARNING_TEXTURE, ...)`）叠加暗化警告纹理；悬停时用 tooltip 给出成因文案（未耦合 / 网络未转动 / 网络过载）。成因判定沿用 `shaft.hasNetwork()` 与容量对比，在方块实体侧同步一个成因枚举值供客户端使用，避免客户端猜。

备选：实现自定义 `IWarningTracker` 再 `addWarningTab`——被否，原生警告页签固定在左侧 `(-26, 109)`，两个页签会重叠；且 `GuiWarningTab` 的内容完全由 `WarningType` 枚举驱动，注入不进。

## Risks / Trade-offs

- [两处 `ModifyExpressionValue` 都作用于 `renderForeground`，目标描述符相近易配错] → 标题用有参重载、副标题用无参重载，编译期描述符即校验；`@Inject` 默认 `require = 1`，注入失败会在启动时报错而非静默
- [应力页激活时把所有类型页签设为可见，若某类型页签原本因配置不可用（`active=false`）仍可见但不可点] → 保持 `active` 不动，只动 `visible`；不可用的类型在原生页同样不可点
- [正面格用 `DARK_GRAY` 与"未选 = GRAY"并存，可能被误读为另一个可选状态] → tooltip 明确写"正面锁定"，且正面格点击不产生任何变化
- [三读数并入能量页签 tooltip 后，能量页签的点击行为仍是切换能量单位，可能与"读数入口"预期冲突] → 不改点击行为，读数纯展示
- [新增 `syncedStressRpm` 增加每 tick 同步开销] → `SyncableInt` 仅在值变化时下发，转速稳定时为常量
- [页签可见性收敛后，若将来新增更多类型页签导致超过 4 个，第二列布点需同步] → `aenx$refreshTabs` 只算可见性，布点仍由原生构造循环决定；应力页签沿用它，天然跟随
- [应力警告盖在进度条上，可能与原生 `NOT_ENOUGH_ENERGY` 的警告同时出现] → 两者视觉相同、位置不同（能量条在左侧、进度条在中部），同时出现不冲突，反而正确表达双门槛

## Migration Plan

纯客户端 UI 与一个同步字段，无存档结构变化、无网络协议破坏性变更（新增 `SyncableInt` 属于容器同步字段，客户端与服务端同版本一起更新）。回滚即 revert 整个 change。

## Open Questions

（无——正面格行为、三读数位置、顶部状态条与弹出按钮处理、页签槽位、警告条是否本次恢复均已由用户确认。）
