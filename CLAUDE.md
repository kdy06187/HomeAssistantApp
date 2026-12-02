# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## 프로젝트

이 저장소 밖에 있는 자체 호스팅 스마트홈 서버용 Android 클라이언트입니다(Java, XML 레이아웃, 단일 `:app` 모듈). 앱은 기기와 직접 통신하지 않고 서버의 REST API만 호출하므로, `dto/`의 요청/응답 형식은 서버 패킷과 일치해야 합니다.

API 기준은 `docs/api-contract.md`(서버 원본 v2.0 사본, 첫 줄에 원본 커밋)입니다. 원본은 서버 저장소 `docs/api-contract.md`이고 사본은 고치지 않고 원본에서 다시 복사합니다. 옛 사본은 `docs/archive/`에 있습니다. `master`는 전환일(서버 v2.0 배포) 전까지 v1.0 사본을 씁니다.

## 명령어

저장소 루트에서 실행합니다. cmd나 PowerShell에서는 `./gradlew` 대신 `gradlew.bat`을 사용합니다.

```bash
./gradlew assembleDebug
```

```bash
./gradlew installDebug
```

```bash
./gradlew lint
```

```bash
./gradlew testDebugUnitTest
```

```bash
./gradlew testDebugUnitTest --tests "com.example.homeassistantapp.viewmodel.CommissionPollerTest"
```

```bash
./gradlew connectedDebugAndroidTest
```

단위 테스트(`app/src/test`)는 상태 판단·입력 검사·오류 처리·색 토큰 같은 로직만 봅니다. 화면·카메라·네트워크 동작은 서버에 연결할 수 있는 기기나 에뮬레이터에서 확인해야 합니다. `local.properties`는 Git으로 관리되지 않으므로, 새로 클론한 저장소나 워크트리에서 SDK를 찾으려면 이 파일을 따로 준비하거나 `ANDROID_HOME`을 설정해야 합니다.

## 아키텍처

리포지토리 계층이 없는 단일 액티비티 MVVM 구조입니다: Fragment → `DeviceViewModel` → `RetrofitClient.getApi()` → `HomeAssistantApi`.

**화면 구성.** `MainActivity`는 하단 탭(홈·기기·설정)에 따라 `HomeFragment`, `DeviceFragment`, `SettingsFragment`를 교체하며, 전환할 때마다 새 인스턴스를 만듭니다. 상세(`DeviceDetailFragment`), 기기 추가(`AddDeviceFragment`), QR 스캔(`QrScanFragment`), 등록 진행(`CommissionProgressFragment`)은 같은 컨테이너 위에 백스택으로 올라가는 전체 화면이고, 열려 있는 동안 하단 탭을 숨깁니다. 시스템 바·키보드 여백은 `MainActivity` 한 곳에서 처리합니다(`EdgeToEdge`, 하단 탭이 숨으면 `BottomInset`).

**공유 상태.** 모든 Fragment가 `requireActivity()` 범위의 `DeviceViewModel` 하나를 함께 씁니다. 여기서 비롯되는 특성은 다음과 같습니다.
- 목록은 홈이 `onStart`마다 `fetchDevices(true)`(Matter 기기 전력 포함)로, 기기 탭이 `fetchDevices()`로 받습니다. 한 번도 받지 못하고 실패하면 두 탭 모두 "불러오지 못함" 화면(`ListScreenState`)을 보입니다.
- 안내는 `MainActivity`가 `notice`(`OneTimeEvent`로 감싼 `Notice`)를 관찰해 Snackbar로 한 번만 띄웁니다(중요 안내는 8초 + "확인"). Toast는 쓰지 않습니다(`NoToastTest`). 통신 실패·토큰 오류는 이 안내 대신 화면 위 연결 배너(`ConnectionBanner`), 제어 실패는 Snackbar + 다시 시도(`ControlFailure`)로 알립니다.
- 연결 상태는 `ConnectionState` 한 객체(정상·닿지 않음·토큰 오류, 1회 안내 플래그, 클라이언트 세대 번호)가 갖고, `ConnectionStateInterceptor`가 모든 응답으로 갱신합니다. 토큰 오류는 설정을 저장하거나 2xx를 받을 때까지 유지됩니다.

**기기 상태 갱신.** `DeviceViewModel.updateDevice()`는 `Device`를 직접 수정한 뒤 같은 목록을 다시 내보냅니다. 따라서 상태가 바뀔 때마다 모든 옵저버가 다시 실행됩니다. `Device.state`에는 서버 값(`ON`, `OFF`, `OFFLINE` 등)과 클라이언트 전용 값 `LOADING`이 들어가고, 제어 중에는 `pendingCommand`("켜는 중…")도 씁니다. 진행 중 요청 수는 `PendingStates`가 셉니다. 목록을 새로 받아도 진행 중 기기의 `LOADING`·`pendingCommand`와 등록 중 임시 항목(id `TEMP_PAIRING`, `isPairing = true`)을 이어 붙이므로, 기기를 순회하며 API를 호출하는 코드는 이 임시 항목을 건너뛰어야 합니다. 202로 받아 둔 명령(예약)은 `ScheduledCommands`가 기기별 명령·예정 시각(`elapsedRealtime`)으로 들고 있다가 목록을 받을 때 `Device.scheduledCommand`로 이어 붙이고, 확인(E5)·200·404·삭제에 지웁니다. 칩 문구는 `ScheduleLabel`, 1초 갱신은 `ScheduleTicker`(예약이 있고 화면이 보일 때만).

**API 결과 처리(계약 v2.0).** 성공은 HTTP 2xx로만 판정하고, 실패 본문은 `ApiError`(`error.code`·`message`)로 읽어 `code`로 분기합니다. 화면 문구는 `ErrorMessages`의 `code`별 앱 문구("…어요", 무슨 일 + 어떻게)이고, `code`가 없거나 모르는 값이면 상태코드별 앱 문구를 씁니다. 서버 `message`는 화면에 쓰지 않습니다.
- 제어 결과는 `ControlOutcome`: 200 반영, 202 예약 표시(`ScheduledCommands`) + `delaySeconds`+5초 뒤 상태 재확인(`PowerOffRecheck`), 예약 중 반대 명령은 취소, 409 요청 전 상태, 502 오프라인, 404 목록 새로고침.
- 기기 등록은 요청이 바로 202 `jobId`를 돌려주고, `CommissionPoller`가 작업 상태를 2초마다 최대 210초 묻습니다. 진행 상태는 `CommissionStatus`, 화면 문구는 `CommissionScreen`입니다. 입력은 보내기 전에 `CommissionInputValidator`·`SettingsInputValidator`로 검사합니다.

**홈 타일·상세.** 홈은 2열 타일(`HomeTile` + `HomeTileAdapter`), 기기 탭은 한 줄 목록(`DeviceAdapter`)이고 순서는 둘이 함께 쓰는 `DeviceOrder`가 저장합니다. 타일 꾸미기(전력·누적·추이선·1/2칸)는 `TileConfig`/`TileConfigStore`, 추이선 값은 `TrendCache`(일별 7일)가 맡습니다. 상세는 `view/detail/`의 카드(상태·전력·차트·정보)로 나뉘고, Matter 상세가 보이는 동안만 전력을 15초 간격(`EnergyPollSchedule`)으로 묻습니다. 막대 차트는 MPAndroidChart(`EnergyBarChartView`), 추이선은 Canvas(`SparklineView`)로 그립니다.

**네트워크.** `RetrofitClient`는 고정된 Base URL이 없는 정적 홀더입니다. `MainActivity`가 처음 시작할 때(회전 때는 하지 않음) 저장된 설정값으로 생성하고, `SettingsFragment`가 저장할 때 다시 생성합니다. 다시 만들 때마다 세대 번호가 올라 옛 클라이언트의 늦은 응답은 연결 상태를 바꾸지 않습니다. 연결 테스트는 상태를 바꾸지 않는 임시 클라이언트(`createTestApi`)를 씁니다. 모든 요청에 Bearer 토큰을 붙이고(`AuthInterceptor`), 통신은 평문 HTTP입니다(`usesCleartextTraffic`). 호출은 `enqueue`로 하므로 콜백은 메인 스레드에서 실행되며 `LiveData.setValue`를 사용합니다.

**저장소.** 데이터베이스 없이 모두 SharedPreferences에 저장합니다.
- `HomeAssistantPrefs`: `SERVER_IP`, `SERVER_PORT`, `WIFI_SSID`, `CAMERA_PERMISSION_ASKED`. Wi-Fi 값은 커미셔닝 요청에 함께 전송되며, SSID가 설정되기 전에는 기기를 추가할 수 없습니다.
- `SecretPrefs`: API 토큰·Wi-Fi 비밀번호 암호문(Android Keystore, `SecretStore`·`TokenStore`·`WifiPasswordStore`). 백업·기기 이전에서 빠집니다. 옛 위치·평문 값은 시작할 때 옮긴 뒤 지웁니다(`PlainSecretMigration`).
- `DashboardPrefs`: `device_order`(쉼표 구분).
- `TilePrefs`: `tile.<deviceId>`(JSON). 기기 삭제에 성공하면 지웁니다.
- QR 내용은 저장하지 않고 메모리(`QrScanResult`)로만 넘깁니다.

서버 기본 주소(`192.168.219.108:8000`)와 prefs 키는 `network/ServerDefaults`에 한 곳으로 모여 있습니다. 저장된 설정값이 항상 우선이고, 기본값은 처음 실행할 때만 쓰입니다.

## 규칙

- `strings.xml`의 `driver_display_array`와 `driver_value_array`는 인덱스로 대응되므로 순서가 같아야 합니다. 값 `0`은 드라이버 없음을 뜻하며 빈 `driverTypes` 목록으로 전송됩니다.
- 새 의존성은 기존 방식대로 추가합니다. Retrofit, MPAndroidChart, SwipeRefreshLayout은 `app/build.gradle.kts`에 직접 적혀 있고, 나머지(CameraX·ZXing 포함)는 `gradle/libs.versions.toml`에 있습니다. MPAndroidChart를 위해 `settings.gradle.kts`에 JitPack이 활성화되어 있습니다.
- 코드 주석과 사용자에게 보이는 문자열은 한글로 작성하며, UI 문자열은 대부분 `strings.xml`이 아니라 코드에 직접 들어 있습니다.
- 클래스·메서드·변수·테스트 이름은 영어로 쓴다. 주석과 화면 문구만 한글.
- 주석은 코드만 보고 알기 어려운 부분에만 1~2줄로 짧고 명확하게 단다. 계약서 절·불일치 번호·REQ-ID 같은 문서 참조는 쓰지 않고, 긴 설명은 학습 페이지에 쓴다.
- 커밋 메시지는 `feat)` 또는 `fix)` 접두사와 한글 요약을 사용하고, 파일별 메모(`- 파일명 : 변경 내용`)를 덧붙이는 경우가 많습니다.
