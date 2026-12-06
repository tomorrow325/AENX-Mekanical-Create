# mekanical-factory-tiers Specification

## Purpose

定义通用动力工厂的等级阶梯：每一等级对应一组可观察的数值（并行加工路径数、基础应力需求、FE 容量倍率、单格物品上限）与一种方块身份，并规定跨等级升级时仓库内容与应力输入面必须如何保留，以及可选依赖缺席时这些等级的存在性。

## Requirements

### Requirement: 等级阶梯
通用动力工厂 SHALL 提供连续的等级阶梯，每一等级对应唯一一组数值：并行加工路径数、基础应力需求、FE 容量倍率与单格物品上限。阶梯顺序 MUST 为 simulation、basic、advanced、elite、ultimate、absolute、supreme、cosmic、infinite。

#### Scenario: 等级数值单调递增
- **WHEN** 玩家沿阶梯从任一等级升到下一等级
- **THEN** 并行路径数、基础应力需求、FE 容量倍率与单格物品上限均不低于升级前，且至少一项严格增大

#### Scenario: 终极之后仍可继续升级
- **WHEN** 玩家持有一台 ultimate 级通用动力工厂且 Mekanism-Extras 在场
- **THEN** 该机器可继续升级到 absolute、supreme、cosmic、infinite，不会停在 ultimate

### Requirement: 等级数值表
每个等级 SHALL 具有下列固定数值，等级与数值的对应关系 MUST 对同一台机器的所有读取路径一致（并行路径、应力需求、FE 容量、单格上限不得互相矛盾）。

| 等级 | 并行路径 | 基础应力 (SU) | FE 容量倍率 | 单格上限 |
| --- | --- | --- | --- | --- |
| simulation | 1 | 256 | 1× | 64 |
| basic | 3 | 512 | 2× | 64 |
| advanced | 5 | 1024 | 4× | 64 |
| elite | 7 | 2048 | 8× | 128 |
| ultimate | 9 | 4096 | 16× | 256 |
| absolute | 11 | 8192 | 32× | 512 |
| supreme | 13 | 16384 | 64× | 1024 |
| cosmic | 15 | 32768 | 128× | 2048 |
| infinite | 17 | 65536 | 256× | 4096 |

#### Scenario: 并行路径数与等级一致
- **WHEN** 一台 absolute 级通用动力工厂正在加工
- **THEN** 其可同时运行的加工路径数为 11，界面并行读数分母显示 11

#### Scenario: 基础应力随等级翻倍
- **WHEN** 一台无限的通用动力工厂未安装任何速度或能量升级
- **THEN** 其应力需求为 65536 SU

### Requirement: 等级与方块绑定
等级 MUST 由方块身份唯一决定；同一台方块实体在其生命周期内 MUST NOT 在不同等级之间漂移。所有跨等级共用的行为（加工、应力、配置、升级）SHALL 从方块当前的等级读取数值，而非使用等级无关的固定值。

#### Scenario: 同一套逻辑服务全部等级
- **WHEN** 玩家分别放置一台 basic 与一台 cosmic 级通用动力工厂并放入相同原料
- **THEN** 两台机器都能正常加工，并行路径数与应力需求各自按自身等级生效

### Requirement: 单格物品上限按等级生效
每个输入槽与输出槽 SHALL 接受至多该等级单格上限个同种物品；输入与输出 MUST 使用同一上限。超过上限的数量 MUST NOT 被插入该槽，也 MUST NOT 导致已存在的堆叠被截断。

#### Scenario: 高级别可超过原版堆叠
- **WHEN** 玩家把 300 个同种物品放入一台 ultimate 级通用动力工厂的单个输入槽
- **THEN** 该槽最多保留 256 个物品，剩余 44 个留在玩家手中或溢出到其他可接受槽位，已存在的堆叠不被截断

#### Scenario: 低级别仍受原版上限约束
- **WHEN** 玩家把 200 个同种物品放入一台 basic 级通用动力工厂的单个输入槽
- **THEN** 该槽最多保留 64 个，剩余物品留在玩家手中或溢出到其他可接受槽位

### Requirement: 超 64 堆叠的输出预占
当输出槽内的堆叠已超过原版 64 上限时，机器 MUST 仍能正确判断产物能否放入，并继续加工；MUST NOT 因堆叠超过 64 而误判为“输出已满”。

#### Scenario: 输出堆叠超过 64 仍继续加工
- **WHEN** 一台 infinite 级工厂的输出槽已堆有 200 个同种产物，且仍有可加工原料
- **THEN** 机器继续加工并把新产物合并进该槽，进度条不停止、不出现假性的输出阻塞

#### Scenario: 真正塞满时才停止
- **WHEN** 输出槽数量达到该等级单格上限且无其他可接受槽位
- **THEN** 机器停止该路径的加工，且不消耗新的输入材料

### Requirement: 跨等级升级保留仓库
从任一等级升级到更高等级时，机器 SHALL 保留全部输入槽物品、输出槽物品、储存能量、已安装升级与流体储量（流体工厂）。升级后 MUST NOT 出现物品丢失、复制或数量变化。

#### Scenario: 升级保留全部内容
- **WHEN** 一台装有多格不同物品、若干升级与已充电能量的 elite 级工厂升级为 ultimate 级
- **THEN** 升级后每一格的物品种类与数量、能量储量、升级数量均与升级前完全一致

#### Scenario: 连续升级不累积损失
- **WHEN** 机器沿阶梯连续升级四次（ultimate 至 infinite）
- **THEN** 每次升级后的内容都与该次升级前一致，最终内容与原 ultimate 时相同

### Requirement: 可选依赖缺席时的等级可用性
absolute、supreme、cosmic、infinite 四级 SHALL 仅在 Mekanism-Extras 加载时存在。该依赖缺席时，这四级 MUST NOT 被注册，且模组其余部分 MUST 在无该类存在的情况下正常加载与运行。

#### Scenario: 缺席时不注册
- **WHEN** 玩家在未安装 Mekanism-Extras 的环境中启动游戏
- **THEN** 四个新增等级不出现在创造模式物品栏、配方查看器与方块注册表中，且游戏正常启动无报错

#### Scenario: 在场时完整可用
- **WHEN** 玩家在已安装 Mekanism-Extras 的环境中浏览创造模式物品栏
- **THEN** 四个新增等级方块均存在，且各自的等级数值与数值表一致

### Requirement: 升级路径由可选依赖提供
新等级的升级 SHALL 通过 Mekanism-Extras 提供的等级安装器完成，本模组 MUST NOT 为这四个等级自产安装器物品或合成配方。安装器升级 MUST 保留仓库内容。

#### Scenario: 用绝对安装器升级
- **WHEN** 玩家手持 Mekanism-Extras 的绝对等级安装器右键一台 ultimate 级通用动力工厂
- **THEN** 该机器原地变为 absolute 级，仓库内容、能量与升级全部保留

#### Scenario: 无依赖时无升级手段
- **WHEN** 未安装 Mekanism-Extras 且玩家持有 ultimate 级机器
- **THEN** 不存在把这台机器升级到 absolute 的合成或安装器路径；玩家拆除重建得到的是同等级的空白机器

### Requirement: 卸载可选依赖后的存档状态
在 Mekanism-Extras 在场时放置的新等级方块，在卸载该依赖后 MUST 表现为缺失注册条目，而不是被静默替换为其他方块或使存档无法加载。

#### Scenario: 卸载后存档仍可加载
- **WHEN** 玩家在放置过 absolute 级工厂的存档上卸载 Mekanism-Extras 并重新进入
- **THEN** 存档正常加载，该位置原有机器不再存在，存档其余部分不受影响
