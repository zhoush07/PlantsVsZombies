# 项目开发历程总结

> 范围：从项目雏形（git 基线 `0771921`）到当前工作区。  
> 雏形基线约 29 个 Java 源文件，当前为 73 个源文件；另有 26 个回归测试和 1 个测试运行脚本。  
> 名字变更说明：该模式早期称“挑战模式”，采用官方 GOTY 中文“生存模式”墓碑素材后，所有界面文案统一更名为“生存模式”；`Challenge*` 类名、测试名作为内部实现名保留。

## 一页速览

| 方向 | 从雏形之后的主要变化 |
|---|---|
| 玩法扩展 | 三档难度 → 五个冒险关卡；新增商店、生存模式、13 种植物、4 种僵尸、草耙、坚果急救 |
| 内容量 | 植物 6 → 19 种；僵尸 3 → 7 种；商店 5 件商品；新增一批界面、流程与特效辅助类 |
| 体验优化 | 加载页、戴夫开场、选卡界面、游戏内设置、结算面板、原版素材主题、音效与视觉反馈 |
| 质量优化 | 视口可见性修正、音效静音可靠性、边界行为修复、数值平衡 |
| 架构优化 | `ZombieType` 工厂注册表、`SpawnSchedule` 策略、`AudioPort` 依赖倒置、`BattleResultHandler` 结算拆分 |
| 删除/替换 | 删除 `Difficulty.java` 和旧的三档难度；旧合成音实现换成 MP3 + JLayer；结算/生存配置木牌按钮换成 B12/B13/B14；主菜单生存入口改为墓碑石刻牌 |
| 测试与文档 | 临时回归脚本整理进 `tests/`；测试 0 → 24；补齐 `README.md` 与本总结 |

---

## 1. 功能扩展

### 1.1 冒险关卡体系

- 删除原来的三档 `Difficulty`，改为不可变配置类 `Level`，内置五个主线关卡 `L1_1` 到 `L1_5`。
- 每关独立配置：昼夜、地图、初始阳光、僵尸总数、基础金币、首只出怪延迟、出怪间隔衰减、最小间隔、卡槽数和固定出怪序列。
- 新增 `ProgressManager`：把最高解锁进度写入 `progress.txt`（`unlocked=L1_x`），启动时读取。
- 胜利后推进到下一关；主菜单增加关卡选择；完成当前关卡才会解锁下一关。
- 为后来的商店、生存模式提供了统一的数据基础（生存关也是动态构造的 `Level`，但 `challenge=true`）。

### 1.2 植物扩充：6 种 → 19 种

在原有豌豆射手、向日葵、双发射手、寒冰射手、樱桃炸弹、土豆雷的基础上新增 13 种：

- **防线/即时类**：坚果墙、火爆辣椒、寒冰菇、三线射手、地刺、大嘴花、窝瓜；
- **昼夜蘑菇体系**：阳光菇、小喷菇、胆小菇；
- **唤醒机制**：咖啡豆（夜间蘑菇会睡觉，咖啡豆可唤醒）；
- **商店专属**：双胞向日葵、机枪射手（购买后才进入选卡池）。

相关实现要点：

- `Plant` 抽象父类和各类子类扩展；`Peashooter` 用 `update` 模板方法 + `canFire` / `fire` 钩子支持连发、寒冰、三线等变体。
- 新增植物有各自机制：坚果裂纹状态、大嘴花吞食/咀嚼、地刺不阻挡、窝瓜压击、寒冰菇全场冰冻、双胞向日葵产阳光、机枪射手连发等。
- 植物卡表统一在 `PlantType` 枚举中：名称、价格、冷却、卡片素材和工厂函数。

### 1.3 僵尸扩充：3 种 → 7 种

在普通、路障、铁桶僵尸之外新增：

- 旗帜僵尸；
- 橄榄球僵尸；
- 铁门僵尸（护甲机制）；
- 撑杆跳僵尸（跳过阻挡植物）。

`Zombie` 基类扩展了血条、护甲受击、减速/冰冻、死亡/吞食动画、被大嘴花整只吞食等逻辑。

### 1.4 戴夫商店与经济系统

新增一整套会话内经济：

- `RunState`：本次程序运行期间的 `coins`、已购商品和草耙次数；不写存档，重启自然清零。
- `ShopService`：集中的解锁、价格、奖励、购买校验与副作用。
- 商店在最高解锁进度达到 `L1_3` 后开放，与主菜单当前选中的关卡无关。
- 金币来源：通关金币 = 关卡基础金币（120 / 180 / 240 / 300 / 400）+ 剩余阳光 ÷ 5。
- 商店商品（5 件）：

| 商品 | 价格 | 效果 |
|---|---:|---|
| 额外卡槽 | 200 | 本次运行所有关卡选卡上限 6 → 7 |
| 草耙 | 80 | 每份 3 次，开局自动使用 |
| 坚果愈合术 | 200 | 坚果墙回复一次 |
| 双胞向日葵 | 300 | 买断后加入选卡池，可种在空地 |
| 机枪射手 | 400 | 买断后加入选卡池，四连发 |

- `ShopPanel` 负责展示五张商品卡、金币、已售罄/还差多少金币状态；界面只调用 `ShopService.buy()`，不允许自行扣钱。
- 新增 `ShopBalanceTest`、`ShopRulesTest`、`ShopPlantExpansionTest`、`ShopPlantScaleTest` 等验证经济与 UI。
- 商店解锁进度与冒险进度解耦：生存模式奖励只加金币，不会替玩家解锁关卡。

### 1.5 生存模式

- 主菜单新增“生存模式”入口；和商店同期解锁（进度达到 `L1_3`）。入口位于墓碑上冒险模式正下方，使用官方 GOTY 中文石刻牌 `Survival_0.png` / `Survival_1.png`（普通/悬停），与冒险模式同一套悬停、按下反馈。
- 新增 `ChallengeConfig`（不可变配置）与 `ChallengeSetupPanel`。
- 可配置项：
  - 昼夜：白天 / 夜晚；
  - 僵尸总数：1–99；
  - 波数：1–10，且不超过僵尸总数；
  - 起始阳光：0–2000，步长 50；
  - 出怪速度：0.75× / 1× / 1.25× / 1.5×；
  - 僵尸种类：7 种多选，至少选一种，按列表顺序循环组成出怪池。
- 界面支持加减按钮、Shift 点 ± 十步、滚轮微调。
- 生存模式奖励按僵尸威胁值、总数、速度、昼夜和初始阳光计算基础金币，再加剩余阳光 ÷ 5；胜利只发金币、不推进主线、不改变 `selectedLevel`，也没有下一关。
- 配置草稿在同一次运行内保留，重新开始使用同一生存配置。
- 新增 `ChallengeModeTest` 覆盖配置、奖励、轮换池、波次时序、界面点击和控制流。

### 1.6 波次出怪

- `GameModel` 新增真正的生存波次：每波僵尸全部生成后休整，再进入下一波（不要求上一波清场）。
- 每波僵尸数均匀分配，余数给前一波；出怪间隔受速度倍率影响，波间休整 5 秒同比例缩放。
- 界面 HUD 显示“第 X / Y 波　出场 a / N　已消灭 b”。
- 出怪逻辑后来抽为 `SpawnSchedule` 策略（见第 3 节）。

### 1.7 流程、界面与交互

- **启动加载页**：`LoadingPanel`，原版标题背景、Logo 下落、草地/泥土进度条；完成后进入主菜单。
- **戴夫开场**：`DaveIntroPanel`，多段对话 + 打字机效果 + 戴夫语音；可跳过/继续。
- **选卡界面**：`SeedChooserPanel`，按关卡/商店状态给出可选植物，限制 6/7 张，顶栏用羊皮纸提示。
- **游戏内菜单**：`GameOptionsPanel`，原版 Options 素材；音乐音量、音效音量、游戏速度滑杆，声音开关；暂停/继续/重开等。
- **结算面板**：`GameOverlay` 统一承载暂停、失败、胜利；显示关卡、消灭数、剩余阳光、金币、解锁提示和对应按钮。
- **图鉴**：`EncyclopediaPanel` 扩充了新增植物和僵尸的条目，支持翻页与点击交互。
- **主菜单**：增加商店入口（向日葵购物车图标）、生存入口、图鉴、关卡选择、声音开关、退出等。
- **清空存档**：主菜单左上角挂 B1 原版木牌（`SelectorScreen_WoodSign1.png` 原图去绿字，存为 `ClearSave_0/1.png`），绳子顶端在原图 y=0 并按屏幕坐标固定在窗口顶边。首次点击变为“再点一次确认”（3 秒内有效），第二次确认才执行：`ProgressManager.clear()` 删除 `progress.txt`，`RunState.reset()` 清零金币/已购/草耙，`selectedLevel` 与 `challengeDraft` 回初始值，重建主菜单回到 L1_1 并重新锁定商店/生存入口。
- **统一 UI 主题**：`UiTheme`、`PvzButton`、`PvzToggleButton`、`TombstoneButton`、`PvzBarPanel` 等，统一木牌、羊皮纸、石板按钮、九宫格缩放与悬停效果。

### 1.8 音频与声音选项

- 用 `SoundManager` 的 MP3 方案替换了雏形里的 Java 合成音：
  - 短音效启动时预解码成 PCM，放进 3 声部 Clip 池，可并发叠放；
  - 背景音乐用 JLayer 流式播放并循环，支持白天/夜晚曲目、暂停/继续、静音/恢复；
  - 音乐/音效独立音量滑杆与开关。
- 音效种类明显增加：点击、选卡、种植、咖啡豆、铲子、射击、命中、啃咬、爆炸、樱桃、辣椒、土豆雷、冰冻、护甲、割草机、撑杆跳、波次警报、胜负、戴夫配音等。
- 修复静音可靠性：静音后旧音乐线程不会复活；静音时停止正在播放的短音效和胜负音乐；逐帧 `play(1)` 检查代次/静音状态；重新启用可正常恢复。

### 1.9 场景机制与视觉反馈

- 新增割草机：僵尸走到草坪左侧自动启动并横扫一行，每行一台，使用后消耗。
- 新增草耙：开局踩中消耗，对高血量僵尸只结算一次 1800 伤害，即使没死草耙也不能再次触发。
- 新增 `Effect` 接口、`AnimationEffect` / `PlantingEffect` 等效果，支持种植、爆炸、死亡等反馈。
- 新增/完善：僵尸护甲、冻结/减速、撑杆跳等特殊行为，以及种植、爆炸、死亡等视觉特效。
- 修复视野外敌人问题：在 1120×650 下右侧世界被裁切，实际可见右边界约 912；`appearedCount` 只统计真正进入视口的僵尸；植物不会攻击屏幕外目标；宽屏缩放仍使用实际可见边界。

---

## 2. 体验与质量优化

### 2.1 数值与规则平衡

- 金币由 `剩余阳光 / 10` 调整为 `/ 5`，并给五关设置差异化基础金币（120/180/240/300/400）。
- 商店解锁条件以“最高解锁进度 ≥ L1_3”为准，不再受当前选关影响。
- 商店购买失败分支全部无副作用；草耙不能重复囤积；一次性商品有已拥有判断。
- 生存模式奖励公式随难度单调变化，更多/更强僵尸、夜晚、更快速度奖励更高；起始阳光越高，基础奖励越低。
- 生存模式不会推进冒险解锁进度，但商店金币照常到账。

### 2.2 视口与缩放

- 游戏对象位置、点击坐标与窗口缩放同步；1120×480 完整世界与 1120×650 裁切视口使用同一套可见范围逻辑。
- 1120×650、宽屏 1708×1003 等尺寸下，缩放和点击换算保持一致。
- 商店界面在 900×500 与 1708×1003 下做过缩放验证。

### 2.3 UI 素材与可读性

- 原版木牌 A1/A2 普通/悬停、羊皮纸提示、Options 石板、B12/B13/B14 棕色按钮等按素材原图使用。
- 主菜单生存入口改用官方 GOTY 中文资源包（Matrixqlc/PvZ-Portable-Apple 的 PvZ-GOTY-zh-CN-resources）中的原版“生存模式”石碑：`reanim/SelectorScreen_Vasebreaker_button.png` 与 `..._vasebreaker_highlight.png`，原样保存为 `Survival_0.png` / `Survival_1.png`（文件名沿用官方资源内部的历史命名，图中文字为“生存模式”）。
- 冒险入口同步换成同一官方 GOTY 资源包的高清 `SelectorScreen_Adventure_button.png` / `Adventure_highlight.png`（329×143），替换原先 166×70 的低清版。
- 每个按钮按实际文字宽度计算尺寸，避免固定宽度造成文字挤压或按钮过大。
- 修复了一些显示细节：选中 `●` 字形不显示的问题、提示文字与按钮重叠、长标题溢出、羊皮纸字色/对比度、不同窗口尺寸下的布局。

### 2.4 测试与可重复验证

- 过去测试仅存在临时目录；现在 26 个回归测试（`main` 方法形式，无需额外依赖）放在 `tests/`。
- 新增 `tests/run-tests.ps1`：重新编译 `src` + `tests`，逐个运行测试，异常时打印日志，`finally` 恢复 `progress.txt`。
- 测试覆盖：生存、商店、植物、僵尸、音效、视口、植物/僵尸/特效、UI 交互、菜单流程等。
- `README.md` 补充运行方法、目录、架构协作关系、扩展接缝、测试命令和遗留债务。

---

## 3. 架构优化与重构

### 3.1 数据驱动与配置集中

- `Level`：把原本写死的难度枚举变成统一关卡配置对象，主线是静态五项，生存由 `ChallengeConfig.toLevel()` 动态创建。
- `ChallengeConfig`：不可变值对象 + `withXxx()` wither；对数量/波数/阳光做范围约束。
- `ShopService` / `RunState` / `ProgressManager`：商店规则、本次运行经济、存档读写分离。
- `BattleModifiers`：开战时的道具快照，`GameModel` 不直接访问 `RunState` 或存档。

### 3.2 设计模式落地

| 模式 | 落地位置 | 解决的问题 |
|---|---|---|
| 简单工厂 / 类型对象 | `ZombieType`、`PlantType.create()` | 从大 switch / 重复元数据迁移到注册表 |
| 策略 Strategy | `SpawnSchedule`、`StorySpawnSchedule`、`WaveSpawnSchedule` | 主线连续出怪与生存分波从 `GameModel.update()` 分离 |
| 依赖倒置 / 端口 | `AudioPort`、`SoundManagerAudio`、`SoundEffect` | 规则层不再直接依赖静态 `SoundManager`，可注入假音频 |
| 模板方法 | `Peashooter.update()` + `canFire/fire` 钩子 | 射手族复用攻击节奏 |
| 回调/Observer 风格 | `onFinished`、`onLevelChange`、`onStart`、`onBack` | 界面不直接掌控应用导航 |
| 外观 / 适配 | `UiTheme`、`Assets`、`VolumeAudioDevice` | 统一绘制、素材缓存、JLayer 音量包装 |

### 3.3 GameModel 与出怪职责拆分

- 起初 `GameModel.update()` 里通过 `if (level.challenge)` 调用 `updateChallengeSpawning()`，并持有 `spawnTime`、`waveIndex`、`waveSpawned`、`waveGapLeft`。
- 现在 `GameModel` 持有 `SpawnSchedule spawnSchedule`：
  - `StorySpawnSchedule`：连续出怪 + 半程/最终警报；
  - `WaveSpawnSchedule`：波次状态、休整、推进和警报。
- `GameModel` 只保留查询：`currentWaveNumber()`、`waveGapLeft()`，更新时调用 `spawnSchedule.tick(this, STEP)`。
- 行为回归通过 `ChallengeModeTest`、`ArchitectureRefactorTest` 验证，原有时序完全一致。

### 3.4 僵尸类型注册表

- `GameModel.spawnZombie()` 原来的 `switch(level.zombieKind(...))` 已删除，改为 `ZombieType.fromCode(code).create(1000, zombieY)`。
- `ZombieType` 集中维护 7 种僵尸的 `displayName`、`threat`、构造工厂和数字编号顺序。
- `ChallengeConfig` 不再维护单独的僵尸名称数组和威胁值数组，改用 `ZombieType.values()` 与 `.threat`。
- 新增僵尸时预计只需新增 `Zombie` 子类和 `ZombieType` 枚举项。

### 3.5 音频依赖倒置

- 把嵌套枚举 `SoundManager.Sound` 提成顶层 `SoundEffect`。
- 新增 `AudioPort` 接口及 `SoundManagerAudio` 默认实现；`GameModel` 增加注入构造器：
  - `GameModel(level, plants, modifiers, audioPort)`；
  - 原构造器保留，默认 `AudioPort.system()`。
- 模型、植物、僵尸、子弹、割草机、出怪策略都改为经 `GameModel.playSound(...)` 或各自 `attachAudio(...)` 注入同一个端口。
- UI 边缘（按钮点击、控制器播音）仍直接使用系统音频；如此可在保留旧调用点稳定的同时让规则层可测试。
- `ArchitectureRefactorTest` 用 `FakeAudio` 断言模型选卡/射击/命中均写入假端口。

### 3.6 BattleResultHandler 结算拆分

- `GameController.startWith()` 原本把界面绑定、回调注册、奖励、冒险解锁和提示混在 ~80 行方法中。
- 抽出 `BattleResultHandler implements Runnable`：
  - 只结算一次（重复 `onFinished` 不重复发金币）；
  - 胜利时发 `ShopService.grantVictoryReward`；
  - 主线通过 `onAdventureWin` 推进解锁和 `selectedLevel`；
  - 生存不类推、不显示下一关、提示不改冒险进度；
  - 商店是否由未解锁变为已解锁的提示也只计算一次。
- `GameController.startWith()` 只负责挂载界面和注册 handler。

### 3.7 音效引擎可靠性优化

- 短音效预解码成 PCM 并池化，减少首次播放卡顿；多射手同帧射击不再只靠短时间窗口限流，而是 3 声部允许叠加。
- 背景音乐逐帧 `play(1)` 并检查代次/静音，静音时立即停止当前 Clip / 播放器 / 线程。
- 修复“静音后旧音乐线程醒来继续写声卡”的竞态。

### 3.8 UI 代码与交互一致性

- 统一 `UiTheme.Kind` 按钮绘制分支：`WOOD` 保持 A1/A2，新增 `SEED` 使用 B12/B13/B14。
- `GameOverlay` 的“下一关/重新开始/返回主菜单”全部切到 `Kind.SEED`，按文字宽度动态生成 87 / 102 / 117px 按钮。
- `ChallengeSetupPanel` 把固定宽矩形（112/44/126/250px 等）改为按字体宽度计算的动态矩形：昼夜 81、步进 48、速度 105/98/105/111、底部 153/142。
- 对 `B12ButtonAssetTest` 锁定普通 = B12、悬停 = B12+B13、禁用 = B14。
- 主菜单重新排布（最终顺序）：冒险碑 **372×162 @ (455,48)** → 旋转关卡条 → 生存碑 **331×153 @ (461,267)**。两碑均按官方原始宽高比放大到几乎贴住墓碑前侧亮面（左缘约448–466、右缘从849随高度收到771，不进入右侧暗侧面）；整体不压图鉴书或花瓶。
- 关卡条整块绕自身中心顺时针旋转 **8.783°**，角度取 `Adventure_0.png` 底边 alpha 轮廓在 x=40..260 的 OLS 斜率 0.154212，按 372×162 显示比例换算为 `atan(0.154508)`，与冒险模式石碑底边基本平行；原图 `UiStoneLevelPlate.png` 原尺寸 256×58、不调色、不做单应透视。关卡条中心按要求移到 **(630,245)**；几何外接框约 (499.1,196.8)–(760.9,293.2)，实际 alpha 轮廓约 (507,206)–(745,284)，与冒险碑/生存碑的 alpha 轮廓重叠均为0。文字与箭头随整块旋转，鼠标命中用逆旋转换算；`SurvivalMenuGeometryTest` 验证旋转后左右箭头仍能准确点击切换 L1_2/L1_4。

---

## 4. 问题修复记录

- **静音失效 / 声音复活**：修复静音后音乐线程未退出、重新启用旧线程继续播放；静音时停止正在播放的短音效；多次静音/恢复测试通过。
- **屏幕外僵尸提前计为“出现”**：修复 `appearedCount` 与 `spawnedCount` 混淆、植物隔屏攻击的问题；1120×650 的可见世界边界同步修正（约 912）。
- **大嘴花吞食**：确保 5000 血僵尸也能整只吞掉、吞后无灰烬、计入已消灭，咀嚼期间不会吞第二只。
- **草耙过量伤害**：高血量僵尸只受一次 1800 伤害，草耙仍被消耗且不能重复触发。
- **UI 交互/显示**：修复木牌悬停素材错误、按钮文字过挤、提示条遮挡、选中标记缺字、结算与生存界面视觉不统一。
- **结算幂等**：重复触发 `onFinished` 不重复发放金币；生存结算不推进主线。
- **选项开关持久**：声音开关在暂停前/后状态一致，重开面板仍保持当前静音状态。

---

## 5. 删除、替换与迁移

| 旧内容 | 处理方式 | 新内容 |
|---|---|---|
| `Difficulty.java`：轻松/普通/挑战三档难度 | **删除** | `Level` 五关配置 + `ChallengeConfig` 生存模式 |
| 基线 SoundManager：Java 合成音 + `SoundManager.Sound` 嵌套枚举 | **替换/迁移** | 素材 MP3 + JLayer；顶层 `SoundEffect` + `AudioPort` |
| 结算画面的木牌按钮 | **替换** | B12 普通 / B13 悬停叠加 / B14 禁用 |
| 生存配置按钮的木牌样式 | **替换** | 同上；全部改为动态宽度 B12 按钮 |
| 主菜单底部的“挑战模式”小木牌（上一版曾自刻中文挑战碑） | **替换/重排** | 官方 GOTY 中文“生存模式”碑 `Survival_0/1`；两碑放大到几乎贴墓碑正面，关卡条以原始水平图整块旋转约8.78°（与冒险碑底边基本平行、中心630,245），位置在冒险与生存之间，模式更名“生存模式” |
| 生存页固定尺寸矩形布局 | **移除** | 按文字测量的动态 `Rectangle` |
| `GameModel` 内联 `waveIndex/waveSpawned/waveGapLeft/spawnTime` 和 `updateChallengeSpawning()` | **移出/删除** | `WaveSpawnSchedule` 策略对象 |
| `GameModel.spawnZombie()` 的 7 分支僵尸 switch | **删除** | `ZombieType` 枚举 + `create()` 工厂 |
| 生存中重复维护的 `ZOMBIE_NAMES/THREAT` 数组 | **删除** | `ZombieType.displayName/threat` 单一来源 |
| 临时目录里的零散测试 | **迁移** | 仓库 `tests/` 26 个 + `run-tests.ps1` |

---

## 6. 当前状态与后续方向

### 当前状态（本轮重构完成后）

- 主代码 73 个 Java 文件；回归测试 26 个；`progress.txt` 为 `unlocked=L1_5`。
- `tests/run-tests.ps1` 在 Windows PowerShell 5.1 / PowerShell 7 下均可运行，26 / 26 通过；运行前后自动恢复进度文件。
- 规则层已不直接依赖 `SoundManager`；`GameModel` 中不再包含 `level.challenge` 的波次分支；僵尸创建不再按编号 switch。
- 当前工作区的这些变更尚未提交到 git（基线仍为 `0771921`）。

### 还没做的后续优化

- `GameModel.update()` 仍较长，可继续把阳光、碰撞/伤害、割草机、胜负判定拆成协作系统。
- `SoundManager` 仍同时负责 Clip 池、音乐线程和 JLayer 适配，可拆 `SfxPlayer` / `MusicPlayer`。
- `ShopService` 的 `Product` 分支仍较集中，可引入商品注册表或策略来减少新增商品需要修改的地方。
- 73 个类仍在默认包，后续可按 `model` / `entities` / `ui` / `service` / `config` 分包并收紧可见性。
- UI 面板（尤其 `ChallengeSetupPanel`、`ShopPanel`、`EncyclopediaPanel`）仍较集中，可继续抽小组件。
