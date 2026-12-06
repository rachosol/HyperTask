<div align="center">

<img src="../../app/src/main/res/mipmap-xxxhdpi/ic_launcher_round.png" width="96" alt="HyperTask ロゴ" />

# HyperTask

**Xiaomi HyperOS・Android 向けに設計された 100% ローカル動作のビジュアル自動化エンジン（`条件 → 実行 → 終了時`）**

[![プラットフォーム](https://img.shields.io/badge/プラットフォーム-Android%20%2F%20HyperOS-3DDC84?style=flat-square&logo=android&logoColor=white)](https://github.com/rachosol/HyperTask)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.4-7F52FF?style=flat-square&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![最小 SDK](https://img.shields.io/badge/最小%20SDK-24%20(Android%207.0)-0091EA?style=flat-square)](https://developer.android.com/about/versions/nougat)
[![ライセンス](https://img.shields.io/badge/ライセンス-MIT-00C853?style=flat-square)](#作者とライセンス)
[![最新リリース](https://img.shields.io/github/v/release/rachosol/HyperTask?style=flat-square&label=Release&color=FF6D00)](https://github.com/rachosol/HyperTask/releases)

<p>
  <a href="../../README.md">English</a> ·
  <a href="README.es.md">Español</a> ·
  <a href="README.pt.md">Português</a> ·
  <a href="README.fr.md">Français</a> ·
  <a href="README.de.md">Deutsch</a> ·
  <a href="README.it.md">Italiano</a> ·
  <a href="README.zh-CN.md">简体中文</a> ·
  <a href="README.ja.md"><strong>日本語</strong></a> ·
  <a href="README.ko.md">한국어</a> ·
  <a href="README.ru.md">Русский</a>
</p>

</div>

---

## スクリーンショット

<div align="center">

| ルーチンとクイックテンプレート | ブロックスタジオ（`条件 → 実行 → 終了時`） | モニター・センサー・ADB モード |
| :---: | :---: | :---: |
| <img src="../screenshots/01_home.png" width="240" alt="HyperTask ホーム - ルーチンとテンプレート" /> | <img src="../screenshots/02_studio.png" width="240" alt="HyperTask スタジオ - ビジュアルブロックエディタ" /> | <img src="../screenshots/03_monitor.png" width="240" alt="HyperTask モニター - ライブセンサーと ADB モード" /> |

</div>

---

## 主な機能

- **45 種類のモジュラー自動化ブロック（条件 19 種 + アクション 26 種）：** 時間・曜日（日付をまたぐ夜間設定対応）、GPS ジオフェンス、Wi-Fi SSID、テザリング、4G/5G モバイルデータ、機内モード、VPN、NFC、Bluetooth 機器、有線ヘッドセット、メディア再生、バッテリー残量、充電方式、画面・向き・明るさ、フォアグラウンドアプリ（`UsageStats`）、通知キーワードを組み合わせ、システム・オーディオ・表示・メディア・TTS 読み上げ・フロー制御を自動化できます。
- **直感的なドラッグ＆ドロップスタジオ：** 展開可能な 2 列コンパクトパレットに即時検索とカテゴリフィルターを備え、**AND / OR** ロジック切替やカラーラベルでルーチンを素早く組み立てられます。
- **自動復元と終了時アクション（`終了時`）：** **終了時に元に戻す**を有効にすると、条件を満たさなくなった瞬間に設定（テザリング、Wi-Fi、Bluetooth、マナーモード、音量、明るさ、ダークモード、サイレント、画面回転）を自動で元に戻せます。カスタム終了アクションの追加や、**開始テスト**・**終了シミュレーション**にも対応します。
- **HyperOS ネイティブ連携・任意の ADB モード＆自己修復型ユーザー補助：** 標準モードのままでも安全なクイックパネルフォールバックで動作します。[`adb-unlocker/`](../../adb-unlocker/) の Windows/macOS スクリプトを使えば、外部アプリ依存ゼロの独自ユーザー補助サービスによる自動テザリング切替（オン・`終了時` オフ復元）、APK 更新後の `AccessibilityWatchdog` 自動再接続、**モニター**のリアルタイム状態・修復カードを含むバックグラウンド制御を解放できます。
- **10 言語対応＆Android 13+ アプリ別言語：** 日本語、英語、スペイン語、ポルトガル語、フランス語、ドイツ語、イタリア語、簡体字中国語、韓国語、ロシア語に完全対応。複数形リソースと再起動不要のライブ切替を備えています。
- **100% ローカル・プライバシー重視・JSON バックアップ：** アカウント不要、クラウド不要、トラッキングなし。すべてのルーチンを**モニター**タブから JSON 形式でバックアップ・復元できます。

---

## 権限とプライバシー

**すべての処理は端末内で 100% ローカル実行されます。** HyperTask には解析 SDK やトラッカーは一切含まれず、外部サーバーへ通信することもありません。機微な権限は該当ブロックを追加した際にのみオンデマンドで要求されます。

| 権限 | 用途 | 任意か |
| :--- | :--- | :---: |
| `FOREGROUND_SERVICE` (`connectedDevice\|location\|dataSync`) / `RECEIVE_BOOT_COMPLETED` | 常駐通知で 24/7 ローカルエンジンをバックグラウンド維持し、端末再起動後に自動復旧します。 | 任意（24/7 エンジン有効時のみ） |
| `POST_NOTIFICATIONS` | エンジンの稼働ステータスとルーチンからのカスタム通知を表示します。 | 任意 |
| `ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION` / `ACCESS_BACKGROUND_LOCATION` | 画面消灯時も含め GPS ジオフェンス判定と接続中 Wi-Fi の SSID 取得に使用します（Android 仕様）。 | 任意 |
| `BLUETOOTH_CONNECT` | ペアリング済み Bluetooth デバイス一覧の取得および接続・切断の検知を行います。 | 任意 |
| `READ_PHONE_STATE` | 4G/LTE と 5G NR ネットワーク種別を判定します。 | 任意 |
| `ACCESS_NOTIFICATION_POLICY` | サイレントモードおよび完全無音の切替を許可します。 | 任意 |
| `WRITE_SETTINGS` | 画面の明るさ、スリープ時間、画面回転ロックを変更します。 | 任意 |
| `BIND_NOTIFICATION_LISTENER_SERVICE` | 指定アプリやキーワードを含む通知を受信した際にルーチンを起動します。 | 任意 |
| `PACKAGE_USAGE_STATS` | ユーザー補助を使わずにアプリの起動・終了を検知します。 | 任意 |
| `WRITE_SECURE_SETTINGS` & `DUMP` *（ADB）* | 機内モード、モバイルデータ、GPS、テザリング、ダークモード、読書モードのサイレント制御と独自テザリング補助を有効化します。 | 任意（ADB 高度モード） |
| `BIND_ACCESSIBILITY_SERVICE` | ルーチン実行時にポータブルホットスポット等の HyperOS 保護トグルを自動操作するためだけに使用します。 | 任意 |

> **USB デバッグの安全性と免責事項：** 任意の **ADB 高度モード** を有効化し、**モニター**タブに緑色の **ADB モード有効** バッジが表示された後は、セキュリティのため端末の **USB デバッグ** をオフにして構いません。付与された権限は再起動やアプリ更新後も永続します。HyperTask および `adb-unlocker/` のスクリプトは**「現状有姿（as-is）」**で無保証提供され、ADB 高度モードおよびシステム自動化の利用はユーザー自身の責任となります。

---

## インストールと動作要件

- **最小 Android バージョン：** Android 7.0 Nougat（**API 24+**）
- **推奨環境：** **Xiaomi HyperOS 4.0+** / Android 13+（アプリごとの言語設定対応）
- **APK ダウンロード：** 最新の署名済みビルドを [**GitHub Releases**](https://github.com/rachosol/HyperTask/releases) からダウンロードしてください。

### HyperOS の推奨バックグラウンド設定
1. **HyperTask** アイコンを長押し → **アプリ情報** を開きます。
2. **バックグラウンドでの自動起動** をオンにします。
3. **バッテリーセーバー** を **制限なし** に設定します。
4. *（推奨）* 最近使ったアプリ一覧で HyperTask をロックします。
5. *（任意）* [`adb-unlocker/`](../../adb-unlocker/) 内の Windows / macOS スクリプトを実行し、**モニター → 高度モード（ADB）** で **確認** をタップします。

---

## アーキテクチャと技術スタック

- **言語・非同期処理：** Kotlin 2.4、Kotlin Coroutines、`StateFlow` / `Flow` リアクティブ設計。
- **UI・デザインシステム：** 100% Jetpack Compose + Material Design 3、アダプティブ `NavigationBar` / `NavigationRail`、`<plurals>` と `localeConfig` によるホットリロード。
- **アーキテクチャ：** クリーン MVVM（`MainViewModel` + `AppContainer` コンストラクタ DI）とモジュラー自動化エンジン（`BluetoothConnectionTracker`、`ConditionEvaluator`、`ActionExecutor`、`RoutineRevertPlanner`、`AutomationCoordinator`、`AdbPrivilegeManager`、`AccessibilityWatchdog`）。
- **データ永続化：** Room 2.7（`RoutineDao`、`ExecutionLogDao`、明示的マイグレーション）、Jetpack DataStore Preferences、Moshi コード生成による JSON バックアップ。
- **システム API：** `ForegroundService`、`BroadcastReceiver`、`LocationManager`、`AudioManager`、`CameraManager`（ライト）、`VibratorManager`、`TextToSpeech`、`UsageStatsManager`、`NotificationListenerService`、ネイティブ `AccessibilityService`。

---

## 作者とライセンス

**Ramiro Choperena** により作成・メンテナンスされています — [github.com/rachosol](https://github.com/rachosol)。

**MIT ライセンス** の下で配布されています。詳細はリポジトリのライセンス条項をご確認ください。
