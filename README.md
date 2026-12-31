# StormPlane TV — 沙漠风暴（电视遥控器版）

## 项目简介

`StormPlane TV` 是把经典开源安卓手机游戏「沙漠风暴 / StormPlane」重制为**客厅大屏电视版**的适配工程。

原版是一款 2015 年前后风格的竖屏 2D 飞行射击游戏：手指拖动战机、点按钮放导弹、点屏幕开始，
画面按 320×480 手机竖屏设计，逻辑写死在 10 帧/秒。这套交互搬到 75 寸电视上几乎无法游玩——
遥控器没有方向键响应、画面被拉伸或留黑边、帧率低到肉眼可见的"一格一格"。

本项目在不改玩法、不改数值、不换美术的前提下，把整个游戏重新接线到电视上：
**世界坐标改用 720 高度基准等比铺满 16:9、主循环由 10fps 提升到约 60fps 并用时间缩放保持原速、
绘制切到 GPU 硬件画布、按键从零补齐遥控器全键位（方向键移动 / OK 发射 / 返回暂停，菜单界面用焦点模型）**，
并补上电视桌面所需的 Leanback 启动入口与横屏声明。

结果是一份可以直接装到电视上、拿遥控器躺着玩的完整工程：源码、资源、无需 Gradle 的一键构建脚本
和已签名安装包都在这个仓库里。

- **运行环境**：Android TV / 智能电视（Android 6.0+），横屏 16:9；手机、平板同样可装（触屏玩法保留）
- **玩法**：方向键移动战机（支持斜向），OK 发射导弹，返回键暂停
- **手感**：约 60fps 平滑移动，速度、射速、难度与原版完全一致
- **构建**：JDK 17 + Android SDK，`pwsh -File .\build.ps1` 一条命令出 APK（不依赖 Gradle）
- **安装包**：见 [Releases](https://github.com/lornrain/storm-tv/releases)

> 本项目是基于上游 Apache-2.0 代码的衍生版本，原始美术与代码版权归 HurTeng 所有，见 [LICENSE](LICENSE)。

---

## 上游原版的问题

原版是给手机做的，直接搬到电视上会踩这些坑：

| 问题 | 原版实情 |
| --- | --- |
| 输入 | 只有 `onTouchEvent` 拖动战机 + 点击按钮，**没有任何按键通路**，遥控器完全不能用 |
| 画面 | 世界按 320×480 竖屏设计，电视上光标被拉伸/黑边 |
| 帧率 | 主循环写死 `Thread.sleep(100)`，即 **10fps**，大屏上肉眼"一格一格"跳 |
| 绘制 | `sfh.lockCanvas()` 软件画布，CPU 每帧全屏重绘 |
| 启动器 | 只有 `LAUNCHER` 入口，电视桌面（Leanback）不显示 |

## 本版改造内容

1. **世界坐标重算**：以 `DESIGN_HEIGHT = 720` 为基准，`designScale = 屏高 / 720`，
   16:9 电视上世界尺寸恒为 ≈1280×720，所有精灵按屏幕高度等比放大，不拉伸不变形。
2. **横屏铺满**：背景按屏幕高度等比缩放后横向平铺，`clipRect` 分区，避免两张背景互相覆盖。
3. **60fps + 时间缩放**：主循环提升到约 60fps，新增 `timeScale`（本帧耗时 / 原 100ms），
   所有"每帧位移"改为按时间比例推进 —— **帧率提升但游戏速度、射速、难度与原版完全一致**。
   敌机/子弹/道具的生成节奏仍按原 10 次/秒节拍（`animStep()`），精灵动画同理。
4. **GPU 绘制**：`SurfaceHolder.lockHardwareCanvas()`（Android 6+，失败自动回退软件画布），
   全屏贴图交给硬件合成；开启双线性过滤，放大后的精灵不再马赛克。
5. **遥控器适配**（核心）：
   - `pressedKeys` 按键状态表 + `handleKeyDown/handleKeyUp` 钩子，由 `MainActivity` 转发给当前界面
   - 方向键按住连续移动，支持斜向，整机不越界（`clampPlane`）
   - OK / Enter / 数字键盘回车 → 发射导弹（等价手机点击导弹按钮）
   - 返回 / 菜单 / 播放暂停 → 暂停与继续
   - 开始界面、结束界面新增焦点模型：↑↓←→ 切换按钮、选中项换高亮图、OK 确认、切换有音效
6. **规避多线程同时绘屏**：按键回调里不再直接 `drawSelf()`，统一由游戏线程绘制，
   避免两个线程同时锁画布导致的偶发卡死。
7. **电视入口**：`AndroidManifest` 加 `LEANBACK_LAUNCHER`、`screenOrientation="landscape"`、
   `uses-feature touchscreen required=false`；标题改为「沙漠风暴 TV」。

## 遥控器键位

| 界面 | 按键 | 功能 |
| --- | --- | --- |
| 开始/结束界面 | ↑ ↓ ← → | 切换「开始游戏 / 退出游戏」焦点 |
| 开始/结束界面 | OK / Enter | 确认 |
| 游戏中 | ↑ ↓ ← → | 移动战机（支持斜向，按住连续移动） |
| 游戏中 | OK / Enter | 发射导弹 |
| 游戏中 | 返回 / 菜单 / 播放暂停 | 暂停 / 继续 |
| 游戏中 | 双击返回（2 秒内） | 退出游戏 |

触屏操作仍然保留，手机/平板也能装。

## 构建

本仓库**不依赖 Gradle**（上游用的是 AGP 3.0.0 + support-v4，现代 Gradle 已跑不动），
用 `aapt2 → javac → d8 → zipalign → apksigner` 手工链路构建，脚本已附：

```powershell
# Windows PowerShell 7
pwsh -File .\build.ps1
```

脚本会依次探测 `ANDROID_SDK_ROOT` / `ANDROID_HOME` / `D:\Android\Sdk` / `%LOCALAPPDATA%\Android\Sdk`
与 `JAVA_HOME` / `D:\jdk17`，也可显式指定：

```powershell
pwsh -File .\build.ps1 -Sdk "D:\Android\Sdk" -Jdk "D:\jdk17"
```

产物：`build\stormplane-tv.apk`（若 `-Keystore` 指定了自有证书库，会额外产出 `build\stormplane-tv-release.apk`）。

首次构建需要：JDK 17、Android SDK（build-tools 36+、platforms android-34）。

## 安装到电视

1. 电视开启「开发者选项 → USB 调试 / 网络调试」，`adb connect <电视IP>:5555`；
   或者直接把 APK 拷到 U 盘插入电视，用电视自带「文件管理」安装。
2. 部分品牌电视（如 TCL 部分固件）对 adb 侧载有系统级校验（`OverseasAppConfig`，
   报 `INSTALL_FAILED_VERIFICATION_FAILURE`），此时 **adb 装不上，但电视上手动点安装可以**：
   把 APK 放到电视 `内部存储/Download/` 下，用电视文件管理器点开安装即可。

## 版本记录

- **v2.2**：全部音频替换为自制原创音源（消除第三方素材权利风险），新增 [ASSETS.md](ASSETS.md) 资源来源清单。
- **v2.1**：主循环 10fps → 约 60fps + 时间缩放，GPU 硬件画布，遥控器全键位。
- **v2.0**：世界坐标重算、16:9 铺满、Leanback 入口、焦点菜单。

## 目录结构

```
build.ps1                         一键构建脚本（手动 aapt2 链路）
src/main/AndroidManifest.xml      清单（横屏 + Leanback 入口）
src/main/java/com/hurteng/...     源码
  view/BaseView.java              世界坐标、时间缩放、按键状态、GPU 画布
  view/MainView.java              游戏主循环（60fps）、遥控器移动/发射/暂停
  view/ReadyView.java             开始界面（焦点模型）
  view/EndView.java               结束界面
src/main/res/                     图片、布局、字符串
```

## 已知限制

- 美术素材仍是上游的 mdpi 一套，大屏上是放大显示（已开双线性过滤，但分辨率上限在那）。
- Boss 的某些弹道沿用上游 `Math.tan(System.currentTimeMillis())` 之类写法，轨迹较随意，未重做设计。
- 只验证了 Android 11 的 TCL 电视实机，其他品牌/系统版本未逐一测试。
- 构建脚本目前只有 PowerShell 版（Windows）。macOS/Linux 可按 README 相同的 6 步命令照搬。

## 上游项目与授权

本项目是开源游戏 **[StormPlane（沙漠风暴）](https://github.com/HurTeng/StormPlane)** 的电视端衍生版本，
原始项目与版权归 **HurTeng** 所有：

- 上游仓库：<https://github.com/HurTeng/StormPlane>
- 上游作者：HurTeng（Copyright 2016 HurTeng）
- 授权协议：[Apache License 2.0](https://www.apache.org/licenses/LICENSE-2.0)

按 Apache-2.0 的要求，本仓库做了三件事：

1. **保留许可证与版权声明**：[LICENSE](LICENSE) 为原协议全文，版权归属见 [NOTICE](NOTICE)。
2. **声明修改**：被修改的文件（`MainActivity`、`BaseView`、`MainView`、`ReadyView`、`EndView`、
   `plane/*`、`bullet/*`、`AndroidManifest.xml`）在文件头注明了「基于上游修改」；
   具体改动清单见上文「本版改造内容」，详见 [NOTICE](NOTICE)。
3. **不暗示背书**：本仓库与 HurTeng 无隶属关系，未获其背书，也不把上游名称/图标当作本项目商标。

游戏玩法设计、数值常量与**美术资源**均未改动，仅做电视端适配（坐标、帧率、输入、清单）。
**音频资源已全部替换为本项目自制的原创音源**（原因见下方「音频与素材」）。
如果你要基于本仓库继续改，同样需要遵守 Apache-2.0（保留许可与版权声明、声明你的修改）。

## 音频与素材

上游 `game.mp3` 的 ID3 标签带 2013 年的曲目名/流派/艺人字段，属于第三方音乐作品的痕迹；
`shoot.mp3`、`explosion.mp3` 的元数据显示经 Adobe Audition 处理、来源无法从仓库内确认。
Apache-2.0 只覆盖上游有权授权的部分，因此本版（v2.2 起）**把全部 8 个音频替换为自制原创音源**：

| 资源 | 说明 |
| --- | --- |
| `raw/game.wav` | 30 秒芯片音乐循环 BGM（22 kHz 单声道） |
| `raw/shoot.wav`、`explosion*.wav`、`bigexplosion.wav` | 射击 / 爆炸音效 |
| `raw/button.wav`、`raw/get_goods.wav` | 界面按键、拾取道具提示音 |

美术、图标、布局等其余资源仍来自上游，随 Apache-2.0 原样再分发。
逐文件的来源与权利状态见 [ASSETS.md](ASSETS.md)。

## 致谢

感谢 HurTeng 开源这款游戏，让这类老派纵版射击能在电视上重新跑起来。
