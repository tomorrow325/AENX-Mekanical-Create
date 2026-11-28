# Tasks

## 1. 页签可见性收敛与恢复修复

- [x] 1.1 在 `GuiSideConfigurationMixin` 新增 `@Unique aenx$refreshTabs()`：应力页激活时全部原生类型页签 `visible=true` 且应力页签 `visible=false`；未激活时按 `currentType != tab.getTransmissionType()` 还原并令应力页签 `visible=true`；验证：`./gradlew compileJava` 通过
- [x] 1.2 让 `aenx$setStressPage(boolean)` 末尾调用 `aenx$refreshTabs()`，并让 `setCurrentType` 的 TAIL 注入继续走 `aenx$setStressPage(false)`；验证：`grep -n "refreshTabs" src/main/java/io/github/langqi99/mekanicalcreate/mixin/GuiSideConfigurationMixin.java` 显示两处调用点
- [x] 1.3 游戏内验证直接返回路径：从能源页点开应力页签后，能源页签仍可见且可直接点回，返回后能源页签隐藏、其余可见；验证：runClient 手测，连续往返 3 次状态一致

## 2. 六面网格与面格行为

- [x] 2.1 `GuiStressFaceButton` 增加 `locked` 参数并恢复正面格按钮（坐标 `x+67, y+69`）；锁定格点击返回 `true` 但不发送 `SetStressSocketPayload`；验证：`grep -n "RelativeSide.FRONT" src/main/java/io/github/langqi99/mekanicalcreate/mixin/GuiSideConfigurationMixin.java` 有注册行，游戏内点正面格 `SOCKET` 状态不变
- [x] 2.2 未选面颜色改为 `EnumColor.GRAY`、选中保持 `EnumColor.YELLOW`、锁定格用 `EnumColor.DARK_GRAY`，并删除 `renderOutline` 描边；验证：游戏内与原生能源页并排对比，选中/未选着色规则一致
- [x] 2.3 面格 tooltip 补齐为三行（面名 / 状态 / 相邻方块名）；相邻方块图标改用 `getCloneItemStack(new BlockHitResult(...), level, pos, Minecraft.getInstance().player)`；验证：对面放置一个有物品形态的方块时格子出现图标且 tooltip 第三行为该方块名

## 3. 状态条、弹出按钮与副标题

- [x] 3.1 应力页新增固定文案的 `GuiInnerScreen`（坐标 `x+38, y+25`，尺寸 80x12），内容 `MekanismLang.NO_EJECT.translate()`、tooltip `MekanismLang.CANT_EJECT_TOOLTIP`，仅应力页可见；同时保留原生状态条在非应力页可见；验证：游戏内两页切换时顶部状态条始终存在且文案分别为"无法弹出"与"无法弹出/弹出：开启"
- [x] 3.2 应力页激活时 `ejectButton.visible=true` 且 `active=false`，离开时调用原生 `updateTabs()` 恢复 `active`；验证：游戏内应力页该按钮呈灰化、点击无反应，切回能源页后恢复正常
- [x] 3.3 用 `@ModifyExpressionValue` 拦截无参 `MekanismLang.translate()`（描述符 `()Lnet/minecraft/network/chat/MutableComponent;`）把副标题在应力页替换为 `gui.aenx_mekanical_create.stress_config.subtitle`；验证：`./gradlew compileJava` 通过且游戏内应力页底部显示"传动"、能源页仍显示"格子"
- [x] 3.4 应力页签布点改为 `x + ((index) < 4 ? -26 : 156)`、`y + 2 + 28 * (index % 4)`，`index = configTabs.size()`；验证：游戏内应力页签紧接最后一个类型页签、间距 28、无空洞

## 4. 主界面应力读数

- [x] 4.1 `SimulationChamberBlockEntity` 新增 `syncedStressRpm`（`int`），服务端 update 路径写入 `Math.abs(shaft.getSpeed())` 四舍五入值，并注册 `SyncableInt`；验证：`./gradlew compileJava` 通过，`grep -n "syncedStressRpm"` 显示写入、同步与客户端读取三处
- [x] 4.2 `SimulationChamberScreen` 把能量页签换成 `GuiEnergyTab(IGuiWrapper, IInfoHandler)` 构造，提示行 = 原生"使用中/需要"两行 + 应力需求 + 网络容量 + 转速三行，数值取自 `clientStressDemandSu()` / `clientStressSupplySu()` / `clientStressRpm()`；验证：游戏内悬停左下角能量页签显示五行
- [x] 4.3 语言条目新增读数三行（zh_cn / en_us），未耦合时容量与转速显示零；验证：把应力输入面设为"无"后悬停能量页签，容量与转速为 0、需求仍有值

## 5. 应力不足警告

- [x] 5.1 `SimulationChamberBlockEntity` 同步一个应力不足成因标识（未耦合 / 网络未转动 / 容量不足 / 无），与 `stressStarved` 同源计算；验证：`./gradlew compileJava` 通过，gametest `DirectShaftGameTests` 既有断言仍通过
- [x] 5.2 `SimulationChamberScreen` 新增覆盖进度条区域的 `GuiElement`，`tile.isStressStarved()` 为真时按原生 `WARNING_TEXTURE` + `DST_COLOR` 混合叠加暗化警告，悬停显示成因文案；验证：游戏内拔轴出现暗化警告与"未接入传动网络"，接回转动网络后警告消失
- [x] 5.3 语言条目新增三种成因文案（zh_cn / en_us）；验证：游戏内切换三种成因各触发一次，文案不重复、不串台

## 6. 集成验证

- [x] 6.1 新增/扩展 gametest 覆盖本次行为：正面格点击不改 `SOCKET`、应力读数同步字段随耦合变化；验证：`./gradlew runGameTestServer` 全部通过
- [x] 6.2 `./gradlew build` 全量通过（含 `validateBlockDrops`）；验证：`build/libs/` 产出 jar
- [x] 6.3 游戏内并排对照原生能源页与应力页各控件坐标与配色，逐项核对 proposal 与本变更 spec 的"布局对齐原生页"场景；验证：截图对照无空白缺口、页签无空洞
- [x] 6.4 README 更新应力配置说明（页签恢复、正面格锁定、读数位置移入能量页签 tooltip、应力警告）；验证：文档描述与游戏行为一致

## Workflow follow-up

- 按项目评审要求归档本 change（`/opsx:archive`）。
- 归档后核验 `openspec/specs/machine-stress-socket/spec.md` 的"传动配置界面读数"已被 REMOVED、新增三条要求已合入。
