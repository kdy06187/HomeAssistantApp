## 고칠 앱 코드 파일 (파일 · 이유)
- [app/build.gradle.kts](../app/build.gradle.kts) · [gradle/libs.versions.toml](../gradle/libs.versions.toml) — 15분 주기 백그라운드 실행용 `androidx.work:work-runtime` 의존성 추가(`minSdk 26`, `targetSdk 35`).
- [app/src/main/AndroidManifest.xml](../app/src/main/AndroidManifest.xml) — `POST_NOTIFICATIONS`(Android 13+), `ACCESS_NETWORK_STATE`(Wi-Fi 판별) 추가. 위치 권한은 추가하지 않음.
- [app/src/main/java/com/example/homeassistantapp/dto/Device.java](../app/src/main/java/com/example/homeassistantapp/dto/Device.java) — E1 v2.2의 `@SerializedName("offlineSince") public String offlineSince;` 필드 추가.
- [app/src/main/java/com/example/homeassistantapp/network/RetrofitClient.java](../app/src/main/java/com/example/homeassistantapp/network/RetrofitClient.java) — `ConnectionStateInterceptor` 없이 백그라운드 E1 전용 `HomeAssistantApi`를 만드는 팩토리 제공(전역 클라이언트·`apiToken`·`ConnectionState` 미접촉).
- [app/src/main/java/com/example/homeassistantapp/MainActivity.java](../app/src/main/java/com/example/homeassistantapp/MainActivity.java) — 알림 채널 등록, 주기 워커 예약 보장, 기기 삭제 시 알림 상태 정리 연동.
- [app/src/main/java/com/example/homeassistantapp/fragment/SettingsFragment.java](../app/src/main/java/com/example/homeassistantapp/fragment/SettingsFragment.java) — 알림 켜기/끄기 및 권한 요청 UI, 주소·토큰 저장 시 워커/실패 카운트 갱신.
- [app/src/main/res/xml/backup_rules.xml](../app/src/main/res/xml/backup_rules.xml) · [app/src/main/res/xml/data_extraction_rules.xml](../app/src/main/res/xml/data_extraction_rules.xml) — 알림 중복 방지용 로컬 상태 Prefs 파일을 분리할 경우 기기 이전/백업 제외 여부 반영.
- *(신규)* 백그라운드 워커, 순수 Java 알림 판정 로직(30분 경과·중복 억제·연속 2회 미도달), 알림 상태 저장 Store, 집 Wi-Fi 판별기, 알림 발행 헬퍼.

## 따라야 할 기존 패턴 (근거 파일:줄)
- **전역 상태 비오염 API 생성**: [RetrofitClient.java:107-123](../app/src/main/java/com/example/homeassistantapp/network/RetrofitClient.java#L107-L123) — `createTestApi`처럼 `ConnectionStateInterceptor`를 빼고 `AuthInterceptor`만 붙여 배너·401 자동 이동을 차단.
- **콜드스타트 설정·토큰 로드**: [MainActivity.java:57-69](../app/src/main/java/com/example/homeassistantapp/MainActivity.java#L57-L69), [TokenStore.java:24-27](../app/src/main/java/com/example/homeassistantapp/security/TokenStore.java#L24-L27), [ServerDefaults.java:8-10](../app/src/main/java/com/example/homeassistantapp/network/ServerDefaults.java#L8-L10) — 워커는 Activity 없이 뜰 수 있으므로 `HomeAssistantPrefs`와 `TokenStore.read(context)`에서 직접 읽고 토큰은 로그 금지.
- **순수 Java 로직 분리 + JUnit 검증**: [ConnectionState.java:10-73](../app/src/main/java/com/example/homeassistantapp/network/ConnectionState.java#L10-L73), [EnergyLogTimeline.java:16-17,43-58](../app/src/main/java/com/example/homeassistantapp/view/EnergyLogTimeline.java#L16-L58) — Android 의존 없는 상태 전이·ISO 8601 UTC(`yyyy-MM-dd'T'HH:mm:ss'Z'`) 파싱을 분리.
- **권한 요청 단계**: [CameraPermissionStep.java:18-22](../app/src/main/java/com/example/homeassistantapp/view/CameraPermissionStep.java#L18-L22), [QrScanFragment.java:67-71,166-205](../app/src/main/java/com/example/homeassistantapp/fragment/QrScanFragment.java#L166-L205) — 설명 → 요청 → 재요청 → 앱 설정 이동 흐름을 알림 권한에도 동일 적용.
- **Prefs 분리 및 가드 테스트**: [TileConfigStore.java:8-14](../app/src/main/java/com/example/homeassistantapp/view/TileConfigStore.java#L8-L14)처럼 전용 Prefs 파일 분리. 모든 문자열은 "…어요" 말투("…니다" 금지, [PoliteToneTest.java:18-48](../app/src/test/java/com/example/homeassistantapp/viewmodel/PoliteToneTest.java#L18-L48)), Toast 금지([NoToastTest.java:16-29](../app/src/test/java/com/example/homeassistantapp/viewmodel/NoToastTest.java#L16-L29)), 색·14sp 미만 하드코딩 금지([HardcodedStyleTest.java:16-45](../app/src/test/java/com/example/homeassistantapp/view/HardcodedStyleTest.java#L16-L45)).

## 놓치기 쉬운 경계 조건 (요구사항 문장 근거와 함께)
- **"서버가 재시작하면 offlineSince가 새로 잡히고, 재시작 직후에는 OFFLINE 기기가 잠깐 ON/OFF로 보일 수 있다. 같은 끊김을 두 번 알리면 안 된다."** — [docs/api-contract.md:74-78](../docs/api-contract.md#L74-L78)의 60초 헬스체크 창 때문에, `ON`/`OFF` 1회 관측만으로 "복구됨" 처리하거나 `offlineSince` 문자열 일치만 비교하면 재시작 뒤 30분 후 중복 알림이 발생함. 복구 해제는 연속 온라인 확인(또는 유예) 등 보수적 기준이 필요.
- **"30분 넘게 OFFLINE인 기기를 끊길 때마다 한 번만 알린다(E1 offlineSince)."** — `offlineSince`가 `null`·파싱 불가·미래 시각(시계 오차)일 때 방어 필요. 삭제 후 목록에서 빠진 기기의 저장 상태 정리 필요.
- **"집 Wi-Fi인데 서버에 연속 2회 닿지 않으면 서버 꺼짐을 알린다."** — 401·4xx·5xx 응답은 서버에 닿은 것([ConnectionState.java:36-43](../app/src/main/java/com/example/homeassistantapp/network/ConnectionState.java#L36-L43))이므로 네트워크 오류만 미도달로 집계. 서버 미도달 2회 도달 후 복구 전까지 1회만 알리고, 집 밖 이동·정상 응답·설정 변경 시 카운트 리셋. 미도달 동안 개별 기기 오프라인 상태는 초기화하지 않음.
- **"집 밖에서는 확인도 알림도 하지 않는다. 위치 권한은 쓰지 않는 쪽이 우선이다."** — Android에서 Wi-Fi SSID 조회는 위치 권한이 필요하므로 SSID 비교 불가. `TRANSPORT_WIFI` + `LinkProperties`의 IPv4 대역(CIDR)이 설정된 `SERVER_IP`와 같은지 등으로 판별하되, 셀룰러·VPN 및 동일 사설 대역(`192.168.0.x`) 외부 Wi-Fi 오탐 위험에 유의.
- **"백그라운드 확인 결과가 화면의 연결 배너(ConnectionState)를 바꾸면 안 된다."** — [RetrofitClient.java:94](../app/src/main/java/com/example/homeassistantapp/network/RetrofitClient.java#L94)의 `getApi()`를 절대 호출하지 말고, `TokenStore.read()`가 `NONE`/`UNREADABLE`이면 호출 자체를 생략.

## 영향받을 수 있는 다른 파일
- [app/src/test/java/com/example/homeassistantapp/dto/DtoKeysTest.java](../app/src/test/java/com/example/homeassistantapp/dto/DtoKeysTest.java) — `Device.offlineSince` 파싱(`null`/UTC 문자열) 케이스 추가.
- [app/src/test/java/com/example/homeassistantapp/viewmodel/PoliteToneTest.java](../app/src/test/java/com/example/homeassistantapp/viewmodel/PoliteToneTest.java) · [NoToastTest.java](../app/src/test/java/com/example/homeassistantapp/viewmodel/NoToastTest.java) · [HardcodedStyleTest.java](../app/src/test/java/com/example/homeassistantapp/view/HardcodedStyleTest.java) — 신규 알림 문구·설정 UI가 정적 규칙 테스트에 걸리지 않아야 함.
- [app/src/main/java/com/example/homeassistantapp/viewmodel/DeviceViewModel.java](../app/src/main/java/com/example/homeassistantapp/viewmodel/DeviceViewModel.java) — `deviceDeleted` 이벤트([MainActivity.java:155-158](../app/src/main/java/com/example/homeassistantapp/MainActivity.java#L155-L158))에 맞춰 삭제된 기기의 알림 이력 제거 연동.
- `app/src/main/res/layout/fragment_settings.xml` *(목록 외 레이아웃)* — 설정 화면에 알림 스위치를 추가할 경우 수정 필요.

## 요구사항에서 애매한 점 (구현 전에 확인할 것)
1. **위치 권한 없는 "집 Wi-Fi" 판별 기준**: `TRANSPORT_WIFI` + `SERVER_IP` 동일 서브넷 매칭으로 갈지, 외부 Wi-Fi(예: 같은 `192.168.0.x` 카페)에서 2회 실패 시 "서버 꺼짐" 오알림을 허용할지(또는 이전에 서버 응답을 받은 네트워크 정보로 제한할지).
2. **재시작 직후 잠깐 `ON`/`OFF` 복구 억제 기준**: 몇 회 연속 온라인(예: 2회 = 30분) 또는 몇 분 경과를 "진짜 복구"로 보고 알림 이력을 초기화할지.
3. **알림 설정·권한 요청 시점**: 설정 화면에 알림 ON/OFF 토글을 둘지, 기본값(켜짐/꺼짐)과 `POST_NOTIFICATIONS` 요청 시점(첫 실행 vs 설정 토글).
4. **알림 묶음·탭 동작**: 여러 기기가 동시에 30분 초과 OFFLINE일 때 기기별 개별 알림 vs 요약 1건, 알림 탭 시 이동 화면(홈/기기 목록/해당 기기 상세).
5. **백그라운드 401 처리**: 401을 받으면 조용히 건너뛸지(배너 변경 금지), 별도 알림을 보낼지.

## 읽지 않아도 되는 파일
- 기기 상세·에너지·홈 타일: `fragment/HomeFragment.java`, `fragment/DeviceFragment.java`, `fragment/DeviceDetailFragment.java`, `fragment/TileCustomizeSheet.java`, `fragment/ForceOffDialog.java`, `fragment/DeleteDeviceDialog.java`, `view/detail/*`, `view/EnergyBarChartView.java`, `view/SparklineView.java`, `view/HomeTile*.java`, `view/DeviceAdapter.java`, `view/PeriodRange.java`, `view/TrendValues.java`, `viewmodel/Energy*.java`, `viewmodel/TrendCache.java`, `viewmodel/HistoryResult.java`, `viewmodel/ForceOff*.java`, `viewmodel/PowerOffRecheck.java`, `viewmodel/ScheduledCommands.java`.
- 기기 등록·QR 스캔: `fragment/AddDeviceFragment.java`, `fragment/CommissionProgressFragment.java`, `view/Qr*.java`, `view/CommissionScreen.java`, `viewmodel/Commission*.java`, `viewmodel/QrScanResult.java`, `network/CommissionInputValidator.java`.
- E1 외 DTO·마이그레이션·관련 테스트: `dto/AddDeviceRequest.java`, `dto/CommissionJobResponse.java`, `dto/Control*.java`, `dto/DeleteDevice*.java`, `dto/DeviceStateResponse.java`, `dto/Energy*.java`, `security/WifiPasswordStore.java`, `security/PlainSecretMigration.java` 및 위 영역의 단위 테스트.

## 총괄 정리 (2026-12-22)
애매한 점 1~3은 `docs/REQ-24_변경목록.md` 8절에서 사용자에게 묻는다. 4(기기별 알림, 누르면 앱 열기)와 5(401은 알리지 않음)는 요구 범위에 맞춰 변경 목록 2절에서 정했다.
