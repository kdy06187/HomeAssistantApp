## 고칠 앱 코드 파일 (파일 · 이유)
- [ControlRequest.java](../app/src/main/java/com/example/homeassistantapp/dto/ControlRequest.java) · 선택 필드 `Boolean force` 추가(`null`이면 Gson이 키 생략, 강제 시에만 `Boolean.TRUE`).
- [ControlOutcome.java](../app/src/main/java/com/example/homeassistantapp/viewmodel/ControlOutcome.java) · `409` 중 `PC_AGENT_UNAVAILABLE`를 기존 `BLOCKED`와 분리.
- [DeviceViewModel.java](../app/src/main/java/com/example/homeassistantapp/viewmodel/DeviceViewModel.java) · `force` 전송 진입점 추가, OFF + 409 `PC_AGENT_UNAVAILABLE` 시 확인 창 1회성 `LiveData` 발행(원래 상태 복원, 실패 Snackbar 미표시).
- [MainActivity.java](../app/src/main/java/com/example/homeassistantapp/MainActivity.java) (+ 신규 확인 `DialogFragment` 1개 권장) · ViewModel 확인 이벤트를 한 곳에서 관찰해 대화상자 표시, "강제로 끄기" 클릭 시에만 `force:true` 전송.
- [ErrorMessages.java](../app/src/main/java/com/example/homeassistantapp/network/ErrorMessages.java) (선택) · 비정상 경로로 `PC_AGENT_UNAVAILABLE`이 일반 실패 처리될 때 쓸 `~해요` 문구 추가 여부 검토.

## 읽어야 할 관련 코드 (파일:줄 · 무엇)
- [api-contract.md](../docs/api-contract.md#L40) · §1.1 `PC_AGENT_UNAVAILABLE`, [E2](../docs/api-contract.md#L86-L109) `force`·409·202 계약.
- [DeviceViewModel.java](../app/src/main/java/com/example/homeassistantapp/viewmodel/DeviceViewModel.java#L196-L256) · `controlDevice` 요청·응답 분기, `ACCEPTED` 예약(45초·재확인), 실패 시 `PendingStates`·`ScheduledCommands` 복원.
- [ControlOutcome.java](../app/src/main/java/com/example/homeassistantapp/viewmodel/ControlOutcome.java#L20-L52) · 현재 409 전체를 `BLOCKED`로 매핑하는 `of()`, `acceptedMessage()`, `failedState()`.
- [MainActivity.java](../app/src/main/java/com/example/homeassistantapp/MainActivity.java#L118-L163) · `OneTimeEvent` 관찰(`controlFailure` "다시 시도"가 `force` 없는 `controlDevice` 호출, `deleteWarning` 대화상자).
- [RetrofitClient.java](../app/src/main/java/com/example/homeassistantapp/network/RetrofitClient.java#L102-L106) · 기본 `GsonConverterFactory.create()` 사용(`null` 필드 직렬화 생략 확인).
- [DeleteDeviceDialog.java](../app/src/main/java/com/example/homeassistantapp/fragment/DeleteDeviceDialog.java#L12-L27) · 파괴적 확인 대화상자 구성 및 오류색 버튼.
- [TileCustomizeSheet.java](../app/src/main/java/com/example/homeassistantapp/fragment/TileCustomizeSheet.java#L42-L49) · `DialogFragment`의 `isStateSaved()`·`findFragmentByTag()` 중복 표시 가드.

## 따라야 할 기존 패턴 (근거 파일:줄)
- **오류 분기·본문 1회 읽기**: `ApiError.from(response)` 1회 호출 후 `error.is("CODE")`로 분기, 서버 `error.message` 직접 표시 금지 ([ApiError.java](../app/src/main/java/com/example/homeassistantapp/network/ApiError.java#L26-L36), [ErrorMessages.java](../app/src/main/java/com/example/homeassistantapp/network/ErrorMessages.java#L6-L8)).
- **말투·UI 규칙**: 모든 문구 `~해요` 체(`"니다"` 금지), `Toast` 금지, 색 하드코딩 금지·위험 버튼은 `MaterialColors.getColor(..., colorError)` ([PoliteToneTest.java](../app/src/test/java/com/example/homeassistantapp/viewmodel/PoliteToneTest.java#L19-L54), [NoToastTest.java](../app/src/test/java/com/example/homeassistantapp/viewmodel/NoToastTest.java#L16-L30), [HardcodedStyleTest.java](../app/src/test/java/com/example/homeassistantapp/view/HardcodedStyleTest.java#L19-L45), [DeleteDeviceDialog.java](../app/src/main/java/com/example/homeassistantapp/fragment/DeleteDeviceDialog.java#L21-L25)).
- **기기명·조사·폴백**: `‘이름’` + `ControlFailure.objectParticle/subjectParticle`, 이름 `null`/빈 문자열 폴백 ([ControlFailure.java](../app/src/main/java/com/example/homeassistantapp/viewmodel/ControlFailure.java#L17-L37), [DeleteNotice.java](../app/src/main/java/com/example/homeassistantapp/viewmodel/DeleteNotice.java#L11-L16)).
- **전역 1회성 UI 이벤트**: 홈·상세 모두 같은 `DeviceViewModel`을 쓰므로 `OneTimeEvent`를 `MainActivity` 한 곳에서만 소비 ([OneTimeEvent.java](../app/src/main/java/com/example/homeassistantapp/viewmodel/OneTimeEvent.java#L7-L21), [MainActivity.java](../app/src/main/java/com/example/homeassistantapp/MainActivity.java#L118-L163)).

## 놓치기 쉬운 경계 조건 (요구사항 문장 근거와 함께)
- *"PC 끄기 응답이 409이고 code가 PC_AGENT_UNAVAILABLE일 때만 확인 창을 띄운다. 다른 409는 지금 그대로."*
  → `ControlOutcome.of`가 현재 모든 409를 `BLOCKED`로 처리함. `COMMAND_BLOCKED`·본문 없는 409·알 수 없는 409 code는 기존 실패 Snackbar 유지. 또한 `"OFF"` 명령일 때만 확인 창을 띄우고, 이미 `force:true`로 보낸 응답에서 다시 확인 창이 무한 반복되지 않게 차단 필요.
- *"보통 요청 JSON에는 force를 넣지 않는다. 강제 요청 실패 뒤 '다시 시도'도 force 없이 보낸다."*
  → 원시 `boolean force`를 쓰면 `"force":false`가 직렬화돼 요구사항 및 [DtoKeysTest.java](../app/src/test/java/com/example/homeassistantapp/dto/DtoKeysTest.java#L61-L63) 실패. 반드시 `Boolean`(기본 `null`) 사용. `ControlFailure`에 `force`를 싣지 않아야 "다시 시도"가 항상 `force` 없이 전송됨.
- *"취소·바깥 누름·뒤로 가기는 요청 0회, 원래 상태 유지."*
  → 409 응답 직후(창 띄우기 전) `setPendingCommand(null)`, `finishLoading(targetId, null)`, `resumeScheduledRecheck(targetId)`로 `LOADING`을 먼저 풀어야 취소 경로마다 누락 없이 원래 상태가 유지됨.
- *"강제 요청의 202는 기존 예약 표시(45초, 켜면 취소)를 그대로 쓴다."*
  → 강제 요청을 별도 콜백으로 나누지 말고 `controlDevice` 공통 응답 흐름의 `ACCEPTED` 분기를 그대로 타야 `ScheduledCommands`·`PowerOffRecheck`·카운트다운이 유지됨.
- *"화면 회전으로 창이 두 번 뜨거나 확인 없이 전송되는 일이 없어야 한다."*
  → `OneTimeEvent` 소비로 회전 시 재표시 방지. 단순 `AlertDialog`는 회전 시 사라지므로, `DialogFragment` + 태그 중복 가드(`findFragmentByTag`·`isStateSaved`)를 쓰면 회전해도 중복·자동전송 없이 안전.

## 영향받을 수 있는 다른 파일 (없으면 '없음')
- [DtoKeysTest.java](../app/src/test/java/com/example/homeassistantapp/dto/DtoKeysTest.java) · `ControlRequest` 직렬화(보통 요청 `force` 미포함 / 강제 요청 `force:true`) 검증 추가.
- [ControlOutcomeTest.java](../app/src/test/java/com/example/homeassistantapp/viewmodel/ControlOutcomeTest.java) · 409 `PC_AGENT_UNAVAILABLE` 분기 검증 추가.
- [ErrorMessagesTest.java](../app/src/test/java/com/example/homeassistantapp/network/ErrorMessagesTest.java) · `ErrorMessages.forCode`에 `PC_AGENT_UNAVAILABLE` 추가 시 `CONTRACT_CODES` 및 `"주세요"` 개수 단언([L19-L39](../app/src/test/java/com/example/homeassistantapp/network/ErrorMessagesTest.java#L19-L39)) 갱신 필요.
- [PoliteToneTest.java](../app/src/test/java/com/example/homeassistantapp/viewmodel/PoliteToneTest.java), [NoToastTest.java](../app/src/test/java/com/example/homeassistantapp/viewmodel/NoToastTest.java), [HardcodedStyleTest.java](../app/src/test/java/com/example/homeassistantapp/view/HardcodedStyleTest.java) · 새로 추가하는 대화상자 문구·스타일이 자동 검증됨.
- (`HomeFragment`, `DeviceDetailFragment`는 기존 `controlDevice(id, command)` 시그니처 유지 시 수정 불필요.)

## 요구사항에서 애매한 점 (구현 전에 확인할 것)
1. **회전 시 열린 창 유지 여부**: 확인 창이 떠 있는 상태로 회전할 때 `DialogFragment`로 창을 유지할지, 닫혀도 되는지.
2. **대화상자 세부 UI**: 제목, 취소 버튼 라벨, 기기명 포함 여부, "강제로 끄기" 버튼에 `DeleteDeviceDialog`처럼 `colorError` 강조를 적용할지.
3. **비정상 409 `PC_AGENT_UNAVAILABLE` 폴백**: `force:true` 전송 후 또는 `"ON"` 명령에서 이 코드가 왔을 때 일반 실패 Snackbar로 폴백할지(`ErrorMessages.forCode` 등록 여부 포함).
4. **창 열린 사이 기기 상태 변화**: 확인 창이 떠 있는 동안 기기가 삭제되거나 `OFF`로 바뀐 경우 창을 자동 닫기할지, 버튼 클릭 시 서버 응답(404/409)에 맡길지.

## 읽지 않아도 되는 파일
- 등록·QR 흐름 전체 (`AddDeviceFragment`, `Commission*`, `Qr*`, `CameraPermissionStep`, `AddDeviceRequest`, `CommissionJobResponse`)
- 전력·차트·추이선·상세 카드 (`Energy*`, `Chart*`, `PowerCard`, `PowerPanel`, `PeriodRange`, `SparklineView`, `Trend*`, `HistoryResult`, `DeviceInfo`, `InfoCard`, `StatusCard`)
- 설정·보안·네트워크 연결배너 (`Settings*`, `security/*`, `AuthInterceptor`, `Connection*`, `ServerDefaults`, `BottomInset`)
- 목록·타일 어댑터/정렬·삭제 DTO (`HomeTile*`, `TileConfig*`, `DeviceAdapter`, `DeviceOrder`, `DeviceRow`, `DeviceStateLabel`, `List*`, `StateChip`, `ScheduleLabel`, `ScheduleTicker`, `DeleteDeviceRequest/Response`) 및 위 영역의 단위 테스트.

## 총괄 결정 (구현 전, 2026-12-22)
1. 회전하면 창을 유지한다. `DialogFragment` 하나를 쓰고, 기다리는 확인은 ViewModel이 상태(`LiveData<ForceOffPrompt>`, 없으면 null)로 가진다. 프로세스가 죽었다 살아나 상태가 없으면 창은 아무것도 보내지 않고 닫힌다.
2. 제목 "강제로 끌까요?", 버튼 "강제로 끄기"(오류 색)·"취소". 문구에 기기 이름을 넣고, 이름이 없으면 "PC".
3. `force: true` 요청이나 끄기가 아닌 명령에서 이 code가 오면 창을 다시 띄우지 않고 일반 실패 Snackbar를 쓴다. `ErrorMessages`에 문구를 넣는다. 다른 기기의 확인 창이 이미 열려 있을 때도 같다.
4. 창이 열린 동안 기기 상태가 바뀌어도 자동으로 닫지 않는다. 누르면 서버 응답(404 등)을 기존대로 처리한다.
5. 확인은 한 번만 통한다(빠르게 두 번 눌러도 요청 1회). 판단은 안드로이드에 기대지 않는 클래스 `ForceOffConfirmation`으로 빼서 단위 테스트한다.
