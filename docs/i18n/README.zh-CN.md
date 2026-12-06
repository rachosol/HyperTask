<div align="center">

<img src="../../app/src/main/res/mipmap-xxxhdpi/ic_launcher_round.png" width="96" alt="HyperTask 徽标" />

# HyperTask

**专为小米 HyperOS 与 Android 打造的 100% 本地 `如果 → 则执行 → 退出时` 可视化自动化引擎**

[![平台](https://img.shields.io/badge/平台-Android%20%2F%20HyperOS-3DDC84?style=flat-square&logo=android&logoColor=white)](https://github.com/rachosol/HyperTask)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.4-7F52FF?style=flat-square&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![最低 SDK](https://img.shields.io/badge/最低%20SDK-24%20(Android%207.0)-0091EA?style=flat-square)](https://developer.android.com/about/versions/nougat)
[![许可证](https://img.shields.io/badge/许可证-MIT-00C853?style=flat-square)](#作者与许可证)
[![最新版本](https://img.shields.io/github/v/release/rachosol/HyperTask?style=flat-square&label=Release&color=FF6D00)](https://github.com/rachosol/HyperTask/releases)

<p>
  <a href="../../README.md">English</a> ·
  <a href="README.es.md">Español</a> ·
  <a href="README.pt.md">Português</a> ·
  <a href="README.fr.md">Français</a> ·
  <a href="README.de.md">Deutsch</a> ·
  <a href="README.it.md">Italiano</a> ·
  <a href="README.zh-CN.md"><strong>简体中文</strong></a> ·
  <a href="README.ja.md">日本語</a> ·
  <a href="README.ko.md">한국어</a> ·
  <a href="README.ru.md">Русский</a>
</p>

</div>

---

## 应用截图

<div align="center">

| 例程与快捷模板 | 积木工作室（`如果 → 则执行 → 退出时`） | 监控、传感器与 ADB 模式 |
| :---: | :---: | :---: |
| <img src="../screenshots/01_home.png" width="240" alt="HyperTask 首页 - 例程与模板" /> | <img src="../screenshots/02_studio.png" width="240" alt="HyperTask 工作室 - 可视化积木编辑器" /> | <img src="../screenshots/03_monitor.png" width="240" alt="HyperTask 监控 - 实时传感器与 ADB 模式" /> |

</div>

---

## 核心特性

- **45 个模块化自动化积木（19 项条件 + 26 项操作）：** 自由组合时间与星期（含跨午夜时段）、GPS 地理围栏、Wi-Fi SSID、便携热点、4G/5G 移动数据、飞行模式、VPN、NFC、蓝牙设备、有线耳机、媒体播放、电量、充电方式、屏幕/方向/亮度、前台应用（`UsageStats`）与通知关键词，并触发系统、音频、显示、媒体、TTS 语音播报与流程控制操作。
- **可视化拖拽工作室：** 采用紧凑且可展开的双列积木面板，支持即时搜索、分类筛选、**且（AND）/ 或（OR）** 条件逻辑与自定义标签颜色。
- **自动还原与退出操作（`退出时`）：** 开启**结束时自动还原**后，当触发条件不再满足时自动撤销可还原开关（热点、Wi-Fi、蓝牙、声音、音量、亮度、深色模式、勿扰模式、屏幕旋转），或追加自定义退出操作，并支持实时**测试进入**与**模拟退出**。
- **原生 HyperOS 深度适配、可选 ADB 模式与无障碍自愈：** 标准模式下开箱即用，受系统限制的开关会自动打开对应快捷面板作为安全回退。通过 [`adb-unlocker/`](../../adb-unlocker/) 中的 Windows/macOS 脚本解锁后台静默切换，包括零外部依赖的内置热点无障碍辅助服务（支持开启与 `退出时` 自动关闭还原）、覆盖更新 APK 后的 `AccessibilityWatchdog` 自动重启恢复，以及**监控**页的实时状态/一键修复卡片。
- **10 种语言与 Android 13+ 应用独立语言：** 完整本地化支持简体中文、英语、西班牙语、葡萄牙语、法语、德语、意大利语、日语、韩语和俄语，支持语法复数与切换语言实时热更新。
- **100% 本地离线、隐私安全、可迁移：** 无需账号、无云端服务器、无数据分析。可在**监控**页面随时以 JSON 格式导出和导入全部例程。

---

## 权限与隐私说明

**所有数据处理均 100% 在您的设备本地完成。** HyperTask 不包含任何追踪 SDK，不上传遥测数据，也不会连接外部服务器。敏感权限仅在您添加对应功能积木时按需申请。

| 权限 | 用途 | 是否可选 |
| :--- | :--- | :---: |
| `FOREGROUND_SERVICE` (`connectedDevice\|location\|dataSync`) / `RECEIVE_BOOT_COMPLETED` | 通过常驻前台通知保持 24/7 本地引擎持续运行，并在设备重启后自动恢复。 | 可选（仅开启 24/7 引擎时） |
| `POST_NOTIFICATIONS` | 显示后台引擎常驻状态通知以及例程触发的自定义提醒。 | 可选 |
| `ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION` / `ACCESS_BACKGROUND_LOCATION` | 在亮屏或息屏状态下判断 GPS 地理围栏并读取当前已连接的 Wi-Fi SSID（Android 系统要求）。 | 可选 |
| `BLUETOOTH_CONNECT` | 获取已配对蓝牙设备列表并监听连接/断开状态。 | 可选 |
| `READ_PHONE_STATE` | 检测当前移动网络为 4G/LTE 还是 5G NR。 | 可选 |
| `ACCESS_NOTIFICATION_POLICY` | 允许切换勿扰模式与完全静音模式。 | 可选 |
| `WRITE_SETTINGS` | 调节屏幕亮度、息屏时间与屏幕旋转锁定。 | 可选 |
| `BIND_NOTIFICATION_LISTENER_SERVICE` | 根据指定应用或通知关键词触发例程。 | 可选 |
| `PACKAGE_USAGE_STATS` | 检测前台应用打开/关闭事件（无需无障碍权限）。 | 可选 |
| `WRITE_SECURE_SETTINGS` 与 `DUMP` *（ADB）* | 解锁后台静默切换（飞行模式、移动数据、GPS、热点、深色模式、护眼模式）并自动启用内置热点辅助服务。 | 可选（ADB 高级模式） |
| `BIND_ACCESSIBILITY_SERVICE` | 仅用于在例程执行时自动切换 HyperOS 受保护开关（例如便携式热点）。 | 可选 |

> **USB 调试安全提示与免责声明：** 启用可选的 **ADB 高级模式** 后，只要在**监控**页面看到绿色的 **ADB 模式已激活** 徽章，即可安全关闭手机上的 **USB 调试**——已授予的权限在重启或更新应用后仍永久保留。HyperTask 及 `adb-unlocker/` 脚本均按**“原样”（as-is）**提供，不附带任何明示或暗示保证；ADB 高级模式与系统自动化属于可选工具，使用风险由用户自行承担。

---

## 安装与运行要求

- **最低 Android 版本：** Android 7.0 Nougat（**API 24+**）
- **推荐系统环境：** **小米 HyperOS 4.0+** / Android 13+（支持应用独立语言）
- **下载 APK：** 前往 [**GitHub Releases**](https://github.com/rachosol/HyperTask/releases) 获取最新签名安装包。

### HyperOS 推荐后台保活设置
1. 长按 **HyperTask** 图标 → **应用信息**。
2. 开启**自启动**（后台自启动）。
3. 将**省电策略**设置为**无限制**。
4. *（推荐）* 在多任务界面下滑锁定 HyperTask，防止被后台清理。
5. *（可选）* 运行 [`adb-unlocker/`](../../adb-unlocker/) 中的 Windows 或 macOS 自动脚本解锁静默 ADB 模式，随后在 **监控 → 高级模式（ADB）** 中点击**检查**。

---

## 架构与技术栈

- **语言与并发：** Kotlin 2.4、Kotlin Coroutines 与 `StateFlow` / `Flow` 响应式数据流。
- **界面与设计系统：** 100% Jetpack Compose + Material Design 3、自适应 `NavigationBar` / `NavigationRail` 布局、`<plurals>` 复数资源与 `localeConfig` 实时热重载。
- **架构设计：** 清晰的 MVVM（`MainViewModel` + `AppContainer` 手动构造注入）搭配模块化引擎（`BluetoothConnectionTracker`、`ConditionEvaluator`、`ActionExecutor`、`RoutineRevertPlanner`、`AutomationCoordinator`、`AdbPrivilegeManager`、`AccessibilityWatchdog`）。
- **本地存储：** Room 2.7（`RoutineDao`、`ExecutionLogDao`、显式数据库迁移）、Jetpack DataStore Preferences 与 Moshi 代码生成（JSON 备份与恢复）。
- **系统 API：** `ForegroundService`、`BroadcastReceiver`、`LocationManager`、`AudioManager`、`CameraManager`（手电筒）、`VibratorManager`、`TextToSpeech`、`UsageStatsManager`、`NotificationListenerService` 及原生 `AccessibilityService`。

---

## 作者与许可证

由 **Ramiro Choperena** 创建并维护 — [github.com/rachosol](https://github.com/rachosol)。

本项目基于 **MIT 许可证**发布。详情请参阅仓库许可证条款。
