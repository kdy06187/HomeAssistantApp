### 발견된 문제

#### 1. [높음] 주소 변경과 워커 동시 실행 시 사전 검증 없이 새 주소로 API 토큰 전송
- **위치**: [OfflineCheckWorker.java:58-72](../app/src/main/java/com/example/homeassistantapp/alert/OfflineCheckWorker.java#L58-L72), [OfflineCheckWorker.java:107-109](../app/src/main/java/com/example/homeassistantapp/alert/OfflineCheckWorker.java#L107-L109), [SettingsFragment.java:373-380](../app/src/main/java/com/example/homeassistantapp/fragment/SettingsFragment.java#L373-L380)
- **일어나는 상황**:
  1. 기존 서버(`192.168.0.10:8000`)로 확인을 마쳐 `AlertState.verifiedNetwork`에 `"bootCount:networkHandle"`이 저장됨.
  2. 워커가 `55줄`(`AppVisibility.isVisible()`)을 통과한 직후 사용자가 앱을 열어 설정에서 IP/포트를 다른 주소(`192.168.0.50:8000`)로 저장함.
  3. 메인 스레드가 `SettingsFragment.java:375-379`에서 새 IP/포트를 `HomeAssistantPrefs`에 `apply()`한 직후, `380줄`(`onServerAddressChanged` → `reset`) 실행 전에 워커가 `59-63줄`을 실행함.
  4. 워커는 구 `AlertState`(기존 서버의 `verifiedNetwork`)와 새 IP/포트를 함께 읽고, `networkKey`에 IP·포트가 없어 `verified == true`로 판단해 토큰 없는 401 사전 확인 없이 새 주소로 `Bearer` 토큰을 바로 보냄.
- **고치는 방법**: `OfflineCheckWorker.networkKey()`에 IP와 포트를 포함(`bootCount + ":" + network.getNetworkHandle() + ":" + ip + ":" + port`)해 검증 캐시가 주소와 항상 묶이게 함.

#### 2. [높음] 확인 도중 알림 권한·채널이 차단되면 알림이 뜨지 않았는데 `notified = true`로 저장되어 알림 누락
- **위치**: [OfflineCheckWorker.java:52](../app/src/main/java/com/example/homeassistantapp/alert/OfflineCheckWorker.java#L52), [OfflineCheckWorker.java:76-85](../app/src/main/java/com/example/homeassistantapp/alert/OfflineCheckWorker.java#L76-L85), [OfflineNotifier.java:63-68](../app/src/main/java/com/example/homeassistantapp/alert/OfflineNotifier.java#L63-L68)
- **일어나는 상황**:
  1. 워커가 `52줄`(`canNotify`)을 통과해 네트워크 요청(`OfflineCheck.run`, 최대 30~60초)을 실행함.
  2. 요청 도중 사용자가 시스템 설정에서 앱 알림 권한 또는 `offline_alert` 채널을 끔.
  3. `finish()`가 `canNotify()`를 재확인하지 않고 `OfflineNotifier.apply()`를 호출함. `show()`는 `SecurityException`을 무시하거나 채널 차단으로 알림이 버려지는데도 `83줄`에서 `notified = true` / `serverNotified = true`를 저장함.
  4. 이후 사용자가 알림을 다시 켜도 이미 알린 상태로 기록돼 있어 해당 끊김·서버 꺼짐 알림이 끝내 오지 않음.
- **고치는 방법**: `OfflineCheckWorker.finish()`의 `synchronized (AlertStateStore.class)` 안에서 `apply()` 전에 `if (!OfflineNotifier.canNotify(context)) return;`을 재확인하고, `OfflineNotifier.apply()`가 `SecurityException` 발생 시 실패를 반환해 `saveIfCurrent()`를 건너뛰게 함.

#### 3. [중간] 백그라운드 확인 도중 앱을 열어도 알림을 띄우고 상태를 저장함 (1절 2번 규칙 불일치)
- **위치**: [OfflineCheckWorker.java:55](../app/src/main/java/com/example/homeassistantapp/alert/OfflineCheckWorker.java#L55), [OfflineCheckWorker.java:76-85](../app/src/main/java/com/example/homeassistantapp/alert/OfflineCheckWorker.java#L76-L85)
- **일어나는 상황**:
  1. 앱이 백그라운드일 때 워커가 `55줄`을 통과해 서버 요청(서버 꺼짐 시 `connectTimeout` 10초 등)에 진입함.
  2. 응답을 기다리는 동안 사용자가 앱을 열어 `MainActivity.onStart()`에서 `AppVisibility.setVisible(true)`가 됨.
  3. 요청 완료 후 `finish()`가 `AppVisibility.isVisible()`를 다시 확인하지 않아, 사용자가 앱 화면(배너·상태 칩)을 보고 있는데도 알림이 뜨고 `AlertState`가 저장됨.
- **고치는 방법**: `OfflineCheckWorker.finish()`의 `synchronized (AlertStateStore.class)` 안에서 `OfflineNotifier.apply()` 전에 `if (AppVisibility.isVisible()) return;`을 재확인함.

#### 4. [중간] `NOTIFICATION_PERMISSION_ASKED`가 백업 대상 `HomeAssistantPrefs`에 저장되어 기기 이전·복원 후 권한 창이 뜨지 않음
- **위치**: [SettingsFragment.java:59](../app/src/main/java/com/example/homeassistantapp/fragment/SettingsFragment.java#L59), [SettingsFragment.java:80](../app/src/main/java/com/example/homeassistantapp/fragment/SettingsFragment.java#L80), [SettingsFragment.java:129](../app/src/main/java/com/example/homeassistantapp/fragment/SettingsFragment.java#L129), [SettingsFragment.java:207](../app/src/main/java/com/example/homeassistantapp/fragment/SettingsFragment.java#L207), [backup_rules.xml:4-6](../app/src/main/res/xml/backup_rules.xml#L4-L6), [data_extraction_rules.xml:4-12](../app/src/main/res/xml/data_extraction_rules.xml#L4-L12)
- **일어나는 상황**:
  1. 기존 폰에서 알림 권한을 한 번 이상 요청해 `HomeAssistantPrefs`에 `NOTIFICATION_PERMISSION_ASKED = true`가 저장됨.
  2. 새 Android 13+ 기기로 이전·복원하면 `AlertPrefs.xml`은 제외되지만 `HomeAssistantPrefs.xml`은 복원되어 `askedBefore == true`가 유지됨.
  3. 새 기기에서는 권한을 요청한 적이 없어 `shouldShowRequestPermissionRationale`이 `false`이므로, 처음 스위치를 켤 때 `NotificationPermissionStep.next(false, true, true, false)`가 `ASK` 대신 `OPEN_SETTINGS`를 반환해 시스템 권한 창이 한 번도 뜨지 않음.
- **고치는 방법**: `KEY_NOTIFICATION_ASKED` 저장 위치를 백업 제외 파일인 [AlertStateStore.java](../app/src/main/java/com/example/homeassistantapp/alert/AlertStateStore.java)(`AlertPrefs`)로 옮김.

#### 5. [낮음] WorkManager 인프로세스 실행 시 VPN·무인터넷 집 Wi-Fi에서 확인 누락
- **위치**: [OfflineCheckWorker.java:88-96](../app/src/main/java/com/example/homeassistantapp/alert/OfflineCheckWorker.java#L88-L96)
- **일어나는 상황**:
  1. Android 9+ 기기에서 집 Wi-Fi에 연결돼 있고 VPN이 켜져 있거나 외부 인터넷이 끊겨 모바일 데이터가 기본 네트워크인 상태.
  2. 앱 프로세스가 살아 있어 WorkManager가 `JobScheduler` 대신 `GreedyScheduler`로 워커를 실행하면 `getNetwork()`가 `null`을 반환함.
  3. `89줄`이 `getActiveNetwork()`(VPN 또는 모바일 데이터)로 폴백해 `isHomeWifi()`가 `false`가 되므로, 집 Wi-Fi에 연결돼 있어도 확인을 건너뜀(토큰이 VPN/모바일 데이터로 새지는 않음).
- **고치는 방법**: `getNetwork()`가 `null`일 때 `getActiveNetwork()`만 보지 말고 연결된 네트워크 목록(`ConnectivityManager.getAllNetworks()`)에서 `isHomeWifi()`를 만족하는 Wi-Fi `Network`를 찾아 그 `SocketFactory`를 사용함.

---

### 브리핑([brief-REQ-24.md](../reviews/brief-REQ-24.md)) 위험 처리 여부

- **서버 재시작 `offlineSince` 변경·잠깐 `ON`/`OFF` 중복 알림**: 처리됨 ([OfflineAlertRules.java:75-98](../app/src/main/java/com/example/homeassistantapp/alert/OfflineAlertRules.java#L75-L98) — 더 이른 `since` 유지, `notified` 저장, 10분 이상 간격 2회 온라인 시에만 복구).
- **`offlineSince` null·파싱 실패·미래 시각 방어 및 삭제 기기 정리**: `offlineSince` 방어는 처리됨([OfflineAlertRules.java:113-122](../app/src/main/java/com/example/homeassistantapp/alert/OfflineAlertRules.java#L113-L122)); 삭제 기기는 다음 E1 폴링(`removeUnlisted`)에서 정리되며 브리핑의 [MainActivity.java:154-157](../app/src/main/java/com/example/homeassistantapp/MainActivity.java#L154-L157) `deviceDeleted` 즉시 연동은 미적용.
- **서버 연속 2회 미도달(401·4xx·5xx 미집계, 1회 제한, 기기 상태 유지)**: 처리됨 ([OfflineCheck.java:43-59](../app/src/main/java/com/example/homeassistantapp/alert/OfflineCheck.java#L43-L59), [OfflineAlertRules.java:43-66](../app/src/main/java/com/example/homeassistantapp/alert/OfflineAlertRules.java#L43-L66); 집 밖 리셋은 승인 규칙대로 2시간 초과로 대체).
- **집 Wi-Fi 판별·셀룰러/VPN 차단·타 내부망 토큰 유출 방지**: 기본 경로는 처리됨([HomeNetwork.java:10-16](../app/src/main/java/com/example/homeassistantapp/alert/HomeNetwork.java#L10-L16), [OfflineCheck.java:36-41](../app/src/main/java/com/example/homeassistantapp/alert/OfflineCheck.java#L36-L41)); 단, 위 1번 주소 변경 경합 경로는 미처리.
- **연결 배너(`ConnectionState`) 비오염·토큰 없을 때 생략·토큰 로그 금지**: 처리됨 ([RetrofitClient.java:124-133](../app/src/main/java/com/example/homeassistantapp/network/RetrofitClient.java#L124-L133), [OfflineCheckWorker.java:45-54](../app/src/main/java/com/example/homeassistantapp/alert/OfflineCheckWorker.java#L45-L54)).
- **권한 요청 단계 및 백업·이전 제외**: 권한 단계([NotificationPermissionStep.java](../app/src/main/java/com/example/homeassistantapp/view/NotificationPermissionStep.java))와 `AlertPrefs.xml` 제외는 처리됐으나, 위 4번(`KEY_NOTIFICATION_ASKED` 위치) 누락 있음.
- **정적 규칙(말투 "…어요"·Toast·하드코딩 스타일) 및 `Device.offlineSince`**: 처리됨 ([Device.java:17-19](../app/src/main/java/com/example/homeassistantapp/dto/Device.java#L17-L19), [AlertAction.java:35-56](../app/src/main/java/com/example/homeassistantapp/alert/AlertAction.java#L35-L56), [fragment_settings.xml:264-330](../app/src/main/res/layout/fragment_settings.xml#L264-L330)).


## 총괄 판단 (2026-12-22, gemini-4-neon-high)
5건 모두 반영했다(수정 1회). 수정 뒤 단위 테스트 385개 통과.
1. 반영. 확인을 마친 서버를 가리는 값(`networkKey`)에 IP와 포트를 넣었다.
2. 반영. 알림을 띄우기 직전에 `canNotify`를 다시 보고, 막혔으면 상태를 저장하지 않는다. 이 검사와 표시 사이의 아주 짧은 틈은 남겨 둔다(`SecurityException`은 잡아서 앱이 죽지 않음).
3. 반영. 같은 자리에서 앱이 보이는지도 다시 본다.
4. 반영. 권한을 물어본 기록을 백업되지 않는 `AlertPrefs`로 옮겼다. 카메라 권한 기록에도 같은 점이 있지만 이번 범위가 아니라 고치지 않았다.
5. 반영. 배정된 네트워크가 없으면 연결된 네트워크 중에서 집 Wi-Fi를 찾는다.
- 브리핑 항목의 "`deviceDeleted` 즉시 연동 미적용"은 그대로 둔다. 승인된 규칙이 "목록에 없으면 기록과 알림을 지운다"이고, 다음 확인 때 정리된다.
