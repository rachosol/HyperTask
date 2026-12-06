<div align="center">

<img src="../../app/src/main/res/mipmap-xxxhdpi/ic_launcher_round.png" width="96" alt="HyperTask 로고" />

# HyperTask

**Xiaomi HyperOS 및 Android용 100% 로컬 `조건 → 실행 → 종료 시` 비주얼 자동화 엔진**

[![플랫폼](https://img.shields.io/badge/플랫폼-Android%20%2F%20HyperOS-3DDC84?style=flat-square&logo=android&logoColor=white)](https://github.com/rachosol/HyperTask)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.4-7F52FF?style=flat-square&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![최소 SDK](https://img.shields.io/badge/최소%20SDK-24%20(Android%207.0)-0091EA?style=flat-square)](https://developer.android.com/about/versions/nougat)
[![라이선스](https://img.shields.io/badge/라이선스-MIT-00C853?style=flat-square)](#작성자-및-라이선스)
[![최신 릴리스](https://img.shields.io/github/v/release/rachosol/HyperTask?style=flat-square&label=Release&color=FF6D00)](https://github.com/rachosol/HyperTask/releases)

<p>
  <a href="../../README.md">English</a> ·
  <a href="README.es.md">Español</a> ·
  <a href="README.pt.md">Português</a> ·
  <a href="README.fr.md">Français</a> ·
  <a href="README.de.md">Deutsch</a> ·
  <a href="README.it.md">Italiano</a> ·
  <a href="README.zh-CN.md">简体中文</a> ·
  <a href="README.ja.md">日本語</a> ·
  <a href="README.ko.md"><strong>한국어</strong></a> ·
  <a href="README.ru.md">Русский</a>
</p>

</div>

---

## 스크린샷

<div align="center">

| 루틴 및 빠른 템플릿 | 블록 스튜디오 (`조건 → 실행 → 종료 시`) | 모니터, 센서 및 ADB 모드 |
| :---: | :---: | :---: |
| <img src="../screenshots/01_home.png" width="240" alt="HyperTask 홈 - 루틴 및 템플릿" /> | <img src="../screenshots/02_studio.png" width="240" alt="HyperTask 스튜디오 - 비주얼 블록 빌더" /> | <img src="../screenshots/03_monitor.png" width="240" alt="HyperTask 모니터 - 실시간 센서 및 ADB 모드" /> |

</div>

---

## 주요 기능

- **45개 모듈형 자동화 블록 (조건 19개 + 동작 26개):** 시간 및 요일(자정을 넘기는 야간 구간 포함), GPS 지오펜스, Wi-Fi SSID, 핫스팟, 4G/5G 모바일 데이터, 비행기 모드, VPN, NFC, Bluetooth 기기, 유선 이어폰, 미디어 재생, 배터리, 충전 방식, 화면/방향/밝기, 포그라운드 앱(`UsageStats`), 알림 키워드를 조합하여 시스템·오디오·화면·미디어·TTS 음성·흐름 제어 동작을 실행합니다.
- **비주얼 드래그 앤 드롭 스튜디오:** 즉시 검색과 카테고리 필터를 지원하는 확장형 2열 블록 팔레트, **AND / OR** 논리 전환, 색상 태그로 루틴을 직관적으로 설계할 수 있습니다.
- **자동 되돌리기 및 종료 동작 (`종료 시`):** **종료 시 원래대로**를 켜면 조건이 해제되는 즉시 가역 설정(핫스팟, Wi-Fi, Bluetooth, 소리, 볼륨, 밝기, 다크 모드, 방해 금지, 화면 회전)을 자동으로 복원하거나 사용자 지정 종료 동작을 실행합니다. 실시간 **진입 테스트** 및 **종료 시뮬레이션**도 제공합니다.
- **네이티브 HyperOS 통합, 선택형 ADB 모드 및 자가 복구 접근성:** 기본 모드에서는 안전한 시스템 빠른 패널 폴백으로 바로 동작합니다. [`adb-unlocker/`](../../adb-unlocker/)의 Windows/macOS 스크립트를 실행하면 외부 앱 의존성 없는 자체 접근성 핫스팟 자동화(켜기 및 `종료 시` 되돌리기), APK 업데이트 후 `AccessibilityWatchdog` 자동 복구, **모니터** 탭의 실시간 상태/복구 카드를 포함한 백그라운드 제어를 활성화할 수 있습니다.
- **10개 언어 및 Android 13+ 앱별 언어 지원:** 한국어, 영어, 스페인어, 포르투갈어, 프랑스어, 독일어, 이탈리아어, 중국어 간체, 일본어, 러시아어를 완벽 지원하며 문법적 복수형과 언어 변경 시 즉각적인 핫 리로드를 제공합니다.
- **100% 로컬, 프라이버시 보장, JSON 백업:** 계정, 클라우드 서버, 분석 추적기가 전혀 없습니다. **모니터** 탭에서 모든 루틴을 JSON 파일로 언제든 내보내고 가져올 수 있습니다.

---

## 권한 및 개인정보 보호

**모든 처리는 기기 내에서 100% 로컬로 수행됩니다.** HyperTask에는 추적 SDK가 없으며 원격 측정 데이터를 전송하거나 외부 서버에 연결하지 않습니다. 민감한 권한은 해당 블록을 추가할 때만 필요한 시점에 요청됩니다.

| 권한 | 목적 | 선택 여부 |
| :--- | :--- | :---: |
| `FOREGROUND_SERVICE` (`connectedDevice\|location\|dataSync`) / `RECEIVE_BOOT_COMPLETED` | 고정 알림과 함께 24/7 로컬 루틴 엔진을 백그라운드에서 유지하고 재부팅 후 자동 복구합니다. | 선택 (24/7 엔진 활성화 시) |
| `POST_NOTIFICATIONS` | 엔진 상태 표시 및 루틴에서 생성하는 사용자 지정 알림을 표시합니다. | 선택 |
| `ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION` / `ACCESS_BACKGROUND_LOCATION` | 화면이 꺼진 상태에서도 GPS 지오펜스를 평가하고 연결된 Wi-Fi SSID를 읽습니다(Android 요구 사항). | 선택 |
| `BLUETOOTH_CONNECT` | 페어링된 Bluetooth 기기 목록을 불러오고 연결/해제 이벤트를 감지합니다. | 선택 |
| `READ_PHONE_STATE` | 활성 모바일 네트워크가 4G/LTE인지 5G NR인지 판별합니다. | 선택 |
| `ACCESS_NOTIFICATION_POLICY` | 방해 금지 모드 및 완전 무음 모드 전환을 허용합니다. | 선택 |
| `WRITE_SETTINGS` | 화면 밝기, 화면 꺼짐 시간, 회전 잠금을 조정합니다. | 선택 |
| `BIND_NOTIFICATION_LISTENER_SERVICE` | 특정 앱 또는 키워드가 포함된 알림 수신 시 루틴을 실행합니다. | 선택 |
| `PACKAGE_USAGE_STATS` | 접근성 권한 없이도 포그라운드 앱 열기/닫기를 감지합니다. | 선택 |
| `WRITE_SECURE_SETTINGS` 및 `DUMP` *(ADB)* | 비행기 모드, 모바일 데이터, GPS, 핫스팟, 다크 모드, 읽기 모드의 무음 백그라운드 제어와 자체 핫스팟 도우미를 활성화합니다. | 선택 (ADB 고급 모드) |
| `BIND_ACCESSIBILITY_SERVICE` | 루틴 실행 시 휴대용 핫스팟 등 보호된 HyperOS 토글을 자동 제어하는 용도로만 사용됩니다. | 선택 |

> **USB 디버깅 보안 안내 및 면책 조항:** 선택형 **ADB 고급 모드**를 활성화한 뒤 **모니터** 탭에 녹색 **ADB 모드 활성** 배지가 표시되면 보안을 위해 휴대전화의 **USB 디버깅**을 꺼도 됩니다. 부여된 권한은 재부팅이나 앱 업데이트 후에도 영구 유지됩니다. HyperTask와 `adb-unlocker/` 스크립트는 보증 없이 **“있는 그대로(as-is)”** 제공되며, ADB 고급 모드 및 시스템 자동화 사용에 따른 책임은 사용자 본인에게 있습니다.

---

## 설치 및 요구 사항

- **최소 Android 버전:** Android 7.0 Nougat (**API 24+**)
- **권장 환경:** **Xiaomi HyperOS 4.0+** / Android 13+ (앱별 언어 설정 지원)
- **APK 다운로드:** [**GitHub Releases**](https://github.com/rachosol/HyperTask/releases)에서 최신 서명된 릴리스를 다운로드하세요.

### HyperOS 권장 백그라운드 설정
1. **HyperTask** 아이콘을 길게 눌러 **앱 정보**로 이동합니다.
2. **자동 시작**(백그라운드 자동 시작)을 활성화합니다.
3. **배터리 절약**을 **제한 없음**으로 설정합니다.
4. *(권장)* 최근 앱 목록에서 HyperTask를 자물쇠로 고정하세요.
5. *(선택)* [`adb-unlocker/`](../../adb-unlocker/)의 Windows 또는 macOS 스크립트를 실행한 뒤 **모니터 → 고급 모드 (ADB)**에서 **확인**을 탭하세요.

---

## 아키텍처 및 기술 스택

- **언어 및 동시성:** Kotlin 2.4, Kotlin Coroutines, `StateFlow` / `Flow` 반응형 파이프라인.
- **UI 및 디자인 시스템:** 100% Jetpack Compose + Material Design 3, 반응형 `NavigationBar` / `NavigationRail`, `<plurals>` 및 `localeConfig` 핫 리로드.
- **아키텍처:** 클린 MVVM (`MainViewModel` + `AppContainer` 수동 생성자 DI) 및 모듈형 자동화 엔진 (`BluetoothConnectionTracker`, `ConditionEvaluator`, `ActionExecutor`, `RoutineRevertPlanner`, `AutomationCoordinator`, `AdbPrivilegeManager`, `AccessibilityWatchdog`).
- **데이터 저장:** Room 2.7 (`RoutineDao`, `ExecutionLogDao`, 명시적 마이그레이션), Jetpack DataStore Preferences, Moshi 코드 생성 기반 JSON 백업/복원.
- **시스템 API:** `ForegroundService`, `BroadcastReceiver`, `LocationManager`, `AudioManager`, `CameraManager`(손전등), `VibratorManager`, `TextToSpeech`, `UsageStatsManager`, `NotificationListenerService`, 네이티브 `AccessibilityService`.

---

## 작성자 및 라이선스

**Ramiro Choperena**가 제작하고 유지 관리합니다 — [github.com/rachosol](https://github.com/rachosol).

**MIT 라이선스**에 따라 배포됩니다. 자세한 내용은 저장소의 라이선스 조항을 참고하세요.
