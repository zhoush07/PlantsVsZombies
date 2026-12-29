# PlantsVsZombies

Java Swing 单机植物大战僵尸复刻：冒险 1-1 到 1-5、生存模式、商店、图鉴、清空存档、暂停与音效。

## 运行

项目根目录必须是当前工作目录（素材路径使用相对路径）。使用 JDK 和随附的 JLayer：

```powershell
$out = Join-Path $env:TEMP 'pvz-build'
javac -encoding UTF-8 -cp 'lib/jlayer-1.0.1.jar' -d $out (Get-ChildItem src -Filter *.java).FullName
java -cp "$out;lib\jlayer-1.0.1.jar" Main
```

也可以在 IntelliJ IDEA 中直接打开项目并运行 `Main`。`progress.txt` 保存冒险解锁进度（当前值 `unlocked=L1_5`）。

## 目录

| 路径 | 内容 |
|---|---|
| `src/` | Java 源码（目前默认包） |
| `graphics/` | 图片、动画和音频素材 |
| `lib/jlayer-1.0.1.jar` | MP3 背景音乐解码 |
| `tests/` | 26 个无第三方框架的回归测试与 `run-tests.ps1` |
| `docs/DEVELOPMENT_HISTORY.md` | 从雏形到当前版本的开发历程总结 |
| `progress.txt` | 冒险解锁进度 |

## 核心协作关系

- `GameController`：应用导航和会话状态（菜单、存档、商店、生存模式草稿、选卡、战斗）；战斗结算委托给 `BattleResultHandler`。
- `GameModel`：一局战斗的规则状态（植物、僵尸、子弹、阳光、割草机、胜负）；出怪由 `SpawnSchedule` 策略负责。
- `GamePanel` / `GameOverlay` / `MainMenuPanel` / `ShopPanel` / `ChallengeSetupPanel` 等：Swing 视图与输入。
- `ShopService` / `RunState` / `ProgressManager`：商店经济、本局金币和解锁进度。
- `SoundManager`：系统音频实现；规则层经 `AudioPort` 注入使用，默认实现为 `SoundManagerAudio`。
- `UiTheme` / `Assets`：统一 UI 绘制与带缓存的素材加载。

## 可扩展的接缝

- **新增植物**：在 `PlantType` 注册名称、价格、冷却、卡片图和工厂；植物类实现 `Plant.update(game, elapsedMs)`。射手族可复用 `Peashooter` 的模板钩子。
- **新增僵尸**：加 `Zombie` 子类并在 `ZombieType` 注册表添加一个枚举项；显示名、威胁值、编号工厂都从这里读取，`GameModel` 不随新增类型修改。
- **新增出怪方式**：实现 `SpawnSchedule` 并在 `SpawnSchedule.forLevel` 选择；主线连续和生存模式分波是两个独立策略。
- **测试注入音频**：实现 `AudioPort`，通过 `new GameModel(level, plants, modifiers, audio)` 注入；模型、植物、僵尸、子弹、割草机都会收到同一个端口。
- **结算**：`BattleResultHandler` 独立负责发奖励（仅一次）、主线推进与生存模式不推主线的区分。

## 测试

在仓库根目录运行：

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\tests\run-tests.ps1
```

或 PowerShell 7：

```powershell
pwsh -File .\tests\run-tests.ps1
```

脚本会把 `src` 和 `tests` 编译到 `%TEMP%\pvz-compile-check`，逐个运行 26 个测试，在 `finally` 中把 `progress.txt` 恢复为运行前内容。可用 `-OutDir <目录>` 换编译输出目录。测试截图在 `%TEMP%\pvz_ui_render` 下。

当前测试覆盖：生存配置/奖励/波次/结算、B12-B14 按钮素材与动态宽度、商店规则与购买流程、冒险/生存解锁、植物/僵尸规则、音效静音、视口、UI 交互与渲染流程等。

## 已知的后续整理项

- 源码仍在默认包；后续可按 `model` / `entities` / `ui` / `service` / `config` 分包，并用包可见性收紧访问。
- `GameModel.update()` 仍较长（约 160 行）；出怪策略已抽出，下一步可继续拆阳光、碰撞/伤害、割草机等系统。
- `SoundManager` 仍同时管 Clip 池、音乐线程和 JLayer 适配；可继续拆 `SfxPlayer` / `MusicPlayer`。
- `ShopService` 仍按 `Product` 分类做购买分支；新增商品较多时可把价格、所有权键和购买效果改为注册表或策略。
- 大部分 UI 面板仍在一个类里兼做布局、命中测试和绘制；`ChallengeSetupPanel` 等新增设置项时可抽小组件。
