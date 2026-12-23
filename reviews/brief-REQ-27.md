## 고칠 앱 코드 파일 (파일 · 이유)
- **수정**
  - [HomeAssistantApi.java](../app/src/main/java/com/example/homeassistantapp/api/HomeAssistantApi.java) · E9(`GET /api/schedules`), E10(`POST /api/schedules`), E11(`PUT /api/schedules/{scheduleId}`), E12(`DELETE /api/schedules/{scheduleId}`) 추가.
  - [ErrorMessages.java](../app/src/main/java/com/example/homeassistantapp/network/ErrorMessages.java) · `SCHEDULE_NOT_FOUND`, `SCHEDULE_LIMIT` 앱 문구 추가.
  - [DeviceDetailFragment.java](../app/src/main/java/com/example/homeassistantapp/fragment/DeviceDetailFragment.java) · [fragment_device_detail.xml](../app/src/main/res/layout/fragment_device_detail.xml) · 상태 카드 바로 아래 예약 카드 배치, 화면 진입 시 E9 조회 및 목록 화면 열기.
  - [ScheduleLabel.java](../app/src/main/java/com/example/homeassistantapp/view/ScheduleLabel.java) · [ScheduledCommands.java](../app/src/main/java/com/example/homeassistantapp/viewmodel/ScheduledCommands.java) · 45초 대기 안내 3곳에서 "예약" 표현 제거(§4).
  - [DeleteNotice.java](../app/src/main/java/com/example/homeassistantapp/viewmodel/DeleteNotice.java) · [CommissionScreen.java](../app/src/main/java/com/example/homeassistantapp/view/CommissionScreen.java) · 기기 삭제 확인·복구 완료 시 예약 멈춤/재실행 안내 추가(D3).
- **신규 (27a → 27b → 27c)**
  - **27a**: `dto/WeeklySchedule.java`, `dto/WeeklyScheduleRequest.java`, `dto/WeeklyScheduleListResponse.java`, `dto/DeleteWeeklyScheduleResponse.java`, `view/WeeklyScheduleLabel.java`(요일·정렬·카드 요약), `view/WeeklyScheduleTime.java`(+09:00 다음 실행·시간대 비교), `view/WeeklyScheduleResult.java`(전용 결과 문구).
  - **27b**: `viewmodel/WeeklyScheduleViewModel.java`(Activity 공유), `view/detail/WeeklyScheduleCard.java` · `res/layout/detail_weekly_schedule_card.xml`, `fragment/WeeklyScheduleListFragment.java` · `view/WeeklyScheduleAdapter.java` · `res/layout/fragment_weekly_schedule_list.xml` · `item_weekly_schedule.xml` · `res/drawable/ic_schedule.xml`.
  - **27c**: `fragment/WeeklyScheduleEditFragment.java` · `res/layout/fragment_weekly_schedule_edit.xml`, `viewmodel/WeeklyScheduleSave.java`(순수 Java 검증·추가 통신 실패 후 중복/저장 판정).

## 읽어야 할 관련 코드 (파일:줄 · 무엇)
- [HomeAssistantApi.java:24-54](../app/src/main/java/com/example/homeassistantapp/api/HomeAssistantApi.java#L24-L54) · Retrofit 메서드·`@Path`/`@Body` 작성 방식.
- [ApiError.java:27-60](../app/src/main/java/com/example/homeassistantapp/network/ApiError.java#L27-L60) · [ErrorMessages.java:10-63](../app/src/main/java/com/example/homeassistantapp/network/ErrorMessages.java#L10-L63) · `errorBody` 1회 읽기, `code` 분기, `isUnauthorized(401)`.
- [DeviceViewModel.java:144-204](../app/src/main/java/com/example/homeassistantapp/viewmodel/DeviceViewModel.java#L144-L204) · 공용 Snackbar 통로 `post(Notice)`, `fetchDevices()`·목록 실패 상태 처리.
- [DeviceDetailFragment.java:53-155, 244-259](../app/src/main/java/com/example/homeassistantapp/fragment/DeviceDetailFragment.java#L53-L155) · 백스택 `open()`, 기기 사라짐 감지 시 `close()`, `onDestroyView` 뷰 참조 해제.
- [DeviceFragment.java:128-167](../app/src/main/java/com/example/homeassistantapp/fragment/DeviceFragment.java#L128-L167) · [ListStateViews.java:17-59](../app/src/main/java/com/example/homeassistantapp/view/ListStateViews.java#L17-L59) · [ListFailureText.java:19-26](../app/src/main/java/com/example/homeassistantapp/view/ListFailureText.java#L19-L26) · 로딩/빈 목록/실패 화면 및 401 시 설정 이동.
- [PeriodRange.java:14-27](../app/src/main/java/com/example/homeassistantapp/view/PeriodRange.java#L14-L27) · `+09:00`(`ZoneOffset.ofHours(9)`) 기준 날짜 계산(`minSdk 26`이라 `java.time` 사용 가능).
- [StatusCard.java:39-45](../app/src/main/java/com/example/homeassistantapp/view/detail/StatusCard.java#L39-L45) · [DeleteDeviceDialog.java:15-26](../app/src/main/java/com/example/homeassistantapp/fragment/DeleteDeviceDialog.java#L15-L26) · 스위치 갱신 패턴, 오류 색 삭제 확인 다이얼로그.
- [ScheduleLabel.java:25-32](../app/src/main/java/com/example/homeassistantapp/view/ScheduleLabel.java#L25-L32) · [ScheduledCommands.java:70-83](../app/src/main/java/com/example/homeassistantapp/viewmodel/ScheduledCommands.java#L70-L83) · [DeleteNotice.java:12-16](../app/src/main/java/com/example/homeassistantapp/viewmodel/DeleteNotice.java#L12-L16) · [CommissionScreen.java:70-75](../app/src/main/java/com/example/homeassistantapp/view/CommissionScreen.java#L70-L75) · 27d 수정 대상 원문.

## 따라야 할 기존 패턴 (근거 파일:줄)
- **안내·401·오류 처리**: 안내는 `DeviceViewModel.post(Notice)`로 `MainActivity` Snackbar 한 통로만 사용([MainActivity.java:122-125](../app/src/main/java/com/example/homeassistantapp/MainActivity.java#L122-L125), Toast 금지 [NoToastTest.java:16-28](../app/src/test/java/com/example/homeassistantapp/viewmodel/NoToastTest.java#L16-L28)). 401은 `ConnectionStateInterceptor` → `MainActivity`가 자동 처리하므로 요청 콜백에서 중복 안내 금지([ErrorMessages.java:60-63](../app/src/main/java/com/example/homeassistantapp/network/ErrorMessages.java#L60-L63)). 서버 `error.message`나 `t.getMessage()` 노출 금지([NoRawErrorTextTest.java:19-23](../app/src/test/java/com/example/homeassistantapp/viewmodel/NoRawErrorTextTest.java#L19-L23)).
- **스위치 리스너 탈부착**: `isPressed()`로 사용자 조작을 가릴 때 `setChecked()` 전에 반드시 `setOnCheckedChangeListener(null)`로 해제([StatusCard.java:40-44](../app/src/main/java/com/example/homeassistantapp/view/detail/StatusCard.java#L40-L44), [SwitchUpdateTest.java:17-33](../app/src/test/java/com/example/homeassistantapp/view/SwitchUpdateTest.java#L17-L33)).
- **색 토큰·글자·말투 가드**: XML/Java 하드코딩 색·`14sp` 미만 금지([HardcodedStyleTest.java:19-45](../app/src/test/java/com/example/homeassistantapp/view/HardcodedStyleTest.java#L19-L45)). D1 노란 경고 카드는 `@color/color_warning_container` / `@color/color_on_warning_container` 사용([colors.xml:21-22](../app/src/main/res/values/colors.xml#L21-L22), `themes.xml`에 attr 미정의). 모든 문자열은 "…어요"체("…니다" 금지, [PoliteToneTest.java:18-53](../app/src/test/java/com/example/homeassistantapp/viewmodel/PoliteToneTest.java#L18-L53)).
- **전체 화면 백스택 & 순수 Java 분리**: `fragmentContainer`에 `replace` + `addToBackStack`으로 열면 하단 탭 숨김과 `BottomInset`이 자동 적용됨([MainActivity.java:81-84, 232-235](../app/src/main/java/com/example/homeassistantapp/MainActivity.java#L81-L84)). 시간·정렬·결과·저장 판정은 Android 비의존 클래스로 분리해 JUnit으로 검증.

## 놓치기 쉬운 경계 조건 (요구사항 문장 근거와 함께)
- **추가(E10) 통신 실패 시 중복 생성 방지**: *"E9를 다시 받아, 보내기 전에 없던 번호로 같은 내용의 예약이 있으면 저장된 것으로 본다… E9도 실패하면 다음 저장 때 E9부터 확인한다"* (§3). 전송 전 기존 `scheduleId` 집합과 요청 내용을 유지해야 하며, 확인 실패 상태에서 재저장 시 E10 전에 E9부터 대조해야 함.
- **E11 전체 교체 & 꺼진 예약 유지**: *"받아 둔 예약의 필드 5개를 모두 보내고 `enabled`만 바꾼다. 응답이 올 때까지 그 줄의 스위치를 잠근다. 실패하면 원래 위치로 되돌린다."* (§2 켜고 끄기), *"꺼진 예약 수정: 꺼진 채로 저장한다"* (§2 추가·수정).
- **+09:00 고정 & 현재 분 제외**: *"지금과 같은 시각: 다음 해당 요일로 계산한다"* (§2), *"`time`은 +09:00 고정"* (계약 E9~E12), *"항상 한국 시간으로 보이고, 다를 때만 안내"* (D2). 폰 시간대가 한국이 아니어도(서머타임 포함) `+09:00`으로 계산하며, `00:00`/`23:59`·월말·연말·꺼진 예약 제외 처리 필요.
- **전체 50개 제한 & 복구로 인한 50개 초과**: *"40개부터 '전체 예약 42/50개', 다 차면 추가를 누를 때 기기별 개수 안내… 받은 목록이 50개보다 적은데 서버가 거절하면 개수를 빼고 알린다"* (D4), *"복구하면 전체가 50개를 넘을 수 있다. '52/50개'처럼 그대로 보이고 50개 이상이면 추가를 막는다"* (§9). 목록 표시는 `deviceId` 필터링이지만 개수·기기별 집계는 E9 **전체 응답** 기준.
- **기기 사라짐·오프라인**: *"기기가 사라짐: 목록과 편집 화면을 닫는다"* (§2), *"404 `DEVICE_NOT_FOUND`: 기기 목록을 다시 받는다"* (§3). 목록·편집 화면 모두 `DeviceViewModel.getDeviceList()`를 관찰해 기기 부재 시 닫기. 오프라인 기기도 추가·수정을 막지 않고 상단 경고만 표시.
- **`lastResult` 조합 & 정렬**: `lastResult`는 `ErrorMessages` 대신 전용 문구 사용(`ACCEPTED`에 "꺼졌어요" 금지, 켜기/끄기 미포함, `null`+날짜 있음 vs `null`+날짜 없음 구분, 모르는 값 오류 색, §2). 계약에 순서 약속이 없어 `time` 오름차순 → `scheduleId` 오름차순으로 앱이 정렬.

## 영향받을 수 있는 다른 파일 (없으면 '없음')
- [ErrorMessagesTest.java](../app/src/test/java/com/example/homeassistantapp/network/ErrorMessagesTest.java) · `CONTRACT_CODES`에 새 코드 2개 추가 필요. 특히 `everyContractCode_hasPoliteText()`가 `"주세요"` 포함 개수를 검증(33-41줄)하므로 문구·테스트 정합성 확인 필요.
- [ScheduleLabelTest.java](../app/src/test/java/com/example/homeassistantapp/view/ScheduleLabelTest.java) · [ScheduledCommandsTest.java](../app/src/test/java/com/example/homeassistantapp/viewmodel/ScheduledCommandsTest.java) · [DeleteNoticeTest.java](../app/src/test/java/com/example/homeassistantapp/viewmodel/DeleteNoticeTest.java) · [CommissionScreenTest.java](../app/src/test/java/com/example/homeassistantapp/view/CommissionScreenTest.java) · 27d 문구 변경에 맞춰 기대값 수정.
- [DtoKeysTest.java](../app/src/test/java/com/example/homeassistantapp/dto/DtoKeysTest.java) · E9~E12 DTO 키 검증 추가 대상(또는 별도 테스트).
- [PoliteToneTest.java](../app/src/test/java/com/example/homeassistantapp/viewmodel/PoliteToneTest.java) · [NoToastTest.java](../app/src/test/java/com/example/homeassistantapp/viewmodel/NoToastTest.java) · [HardcodedStyleTest.java](../app/src/test/java/com/example/homeassistantapp/view/HardcodedStyleTest.java) · [SwitchUpdateTest.java](../app/src/test/java/com/example/homeassistantapp/view/SwitchUpdateTest.java) · 전체 소스 스캔 가드 테스트.
- [MainActivity.java:225-228](../app/src/main/java/com/example/homeassistantapp/MainActivity.java#L225-L228) · 상단 연결 배너의 "다시 시도"는 `viewModel.fetchDevices(true)`만 호출함(예약 목록 화면에서의 배너 재시도 동작 검토 대상).
- [CLAUDE.md](../CLAUDE.md) · 구현 완료 후 사용자 승인받아 구조 설명 갱신(§5).

## 요구사항에서 애매한 점 (구현 전에 확인할 것)
1. **D4 50개 초과 안내 표시 방식 & 미등록 `deviceId` 처리**: 50개 이상일 때 "예약 추가" 탭 시 `Notice.important`(Snackbar) vs `AlertDialog` 중 무엇으로 띄울지, E9에 `deviceList`에 없는 `deviceId`가 섞였을 때 기기별 개수 문구 처리(이름 생략·"다른 기기" 묶음 등).
2. **E10 통신 실패 후 사용자가 폼 값을 수정해 재저장할 때**: 직전 E10의 E9 확인이 실패한 상태에서 사용자가 시각·요일을 바꾼 뒤 다시 저장을 누르면, 이전 요청 기준의 중복 확인 상태를 버리고 새 요청으로 보낼지 여부.
3. **상세 카드의 "다음 실행" 날짜 표기 규칙**: 오늘/내일 외의 날(예: 3일 뒤)을 `"다음 실행: 월 07:30 켜기"` vs `"다음 실행: 12월 28일(월) 07:30 켜기"` 중 무엇으로 통일할지(편집 화면은 `"12월 28일(월) 00:00"` 명시, 상세 카드는 `"오늘 23:00 끄기"` 예시만 있음).
4. **목록 화면 내 404 `SCHEDULE_NOT_FOUND` 및 배너 "다시 시도"**: 이미 목록 화면에서 스위치 토글 중 404가 나면 popBackStack 없이 목록 재조회+안내만 하면 되는지, 상단 연결 배너의 "다시 시도"가 예약 목록도 함께 다시 불러야 하는지.

## 읽지 않아도 되는 파일
- **오프라인 알림(REQ-24)**: `alert/*`, `view/AlertGuide.java`, `view/NotificationPermissionStep.java` 및 관련 테스트(`test/.../alert/*`, `AlertApiTest.java` 등).
- **QR·카메라·기기 등록 입력**: `fragment/QrScanFragment.java`, `view/Qr*.java`, `view/CameraPermissionStep.java`, `viewmodel/QrScanResult.java`, `viewmodel/CommissionPoller.java`, `network/CommissionInputValidator.java`, `dto/AddDeviceRequest.java`, `dto/CommissionJobResponse.java` 및 관련 테스트.
- **보안·설정**: `security/*`, `fragment/SettingsFragment.java`, `network/AuthInterceptor.java`, `network/SettingsInputValidator.java`, `network/ConnectionTestResult.java`, `network/ServerDefaults.java`, `res/xml/*` 및 관련 테스트.
- **홈 타일·전력·차트·제어 세부**: `fragment/HomeFragment.java`, `fragment/TileCustomizeSheet.java`, `fragment/ForceOffDialog.java`, `view/Energy*.java`, `view/SparklineView.java`, `view/TileConfig*.java`, `view/TrendValues.java`, `view/DeviceOrder.java`, `view/DeviceRow.java`, `view/detail/Chart*.java`, `view/detail/Power*.java`, `view/detail/InfoCard.java`, `view/detail/DeviceInfo.java`, `dto/Energy*.java`, `dto/Control*.java`, `dto/DeviceStateResponse.java`, `viewmodel/Energy*.java`, `viewmodel/HistoryResult.java`, `viewmodel/TrendCache.java`, `viewmodel/ForceOff*.java`, `viewmodel/PowerOffRecheck.java` 및 관련 테스트.
- **이전 문서·아카이브**: `analysis/*`, `docs/archive/*`, `docs/APP-*`, `docs/REQ-24_*`, `docs/UI2*`, `reviews/*`.

## 총괄 결정 (2026-12-23)
네 가지 모두 승인된 변경 목록·목업 안에서 정했다.
1. 50개가 찼을 때 추가를 누르면 목업 10번처럼 대화상자. 서버가 거절했을 때(409)는 편집 화면이라 `Notice.important`. 기기 목록에 없는 ID는 "다른 기기"로 묶는다.
2. 이전 요청이 저장됐는지부터 E9로 확인한다. 저장돼 있었고 값이 바뀌었으면 새로 만들지 않고 그 예약을 수정한다. 중복도, 버려진 예약도 생기지 않는다.
3. 어디서나 "12월 28일(월) 07:30"으로 통일한다.
4. 목록에서 404면 화면은 그대로 두고 다시 받는다. 배너의 "다시 시도"로 연결이 돌아오면, 불러오기에 실패해 있던 예약도 다시 받는다.
