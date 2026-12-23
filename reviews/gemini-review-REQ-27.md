# REQ-27 코드 리뷰 (gemini-4-neon-high, 2026-12-23)

1. **[높음] (1)(2) 미확인 추가의 수정 전환 실패 시 중복·버려진 예약 생성** — [WeeklyScheduleViewModel.java:220-235](../app/src/main/java/com/example/homeassistantapp/viewmodel/WeeklyScheduleViewModel.java#L220-L235)
   미확인 추가를 E9로 찾아 값이 달라 `updateFromEdit`으로 전환하기 직전 `unconfirmed = null`로 지워, 해당 수정이 실패하면 편집 화면의 `scheduleId`는 여전히 `NEW`라 재저장 시 E10이 재전송되어 기존 예약이 버려지고 중복 예약이 생깁니다(총괄 결정 2 위반). 수정 전환에 쓴 `added.scheduleId`를 `key` 기준으로 유지해 재시도 시 수정으로 이어가야 합니다.

2. **[높음] (2) `load()`가 옛 응답을 버리면서도 `ok=true`로 콜백 호출** — [WeeklyScheduleViewModel.java:108-120](../app/src/main/java/com/example/homeassistantapp/viewmodel/WeeklyScheduleViewModel.java#L108-L120)
   `request <= lastApplied`로 응답을 무시해도 `finishLoad(true, after)`가 호출되어, 추가/수정/삭제 통신 실패 뒤 E9 확인 중 다른 토글의 `applyLocal()`이 끼어들면 옛 목록으로 반영 여부를 오판(중복 추가 또는 `schedules == null` 시 `ids()` NPE)합니다. 실제로 목록을 갱신했을 때만 `ok=true`로 판정하거나 확인용 조회를 재시도해야 합니다.

3. **[높음] (2) 연결 상태 `OK` 유지 중 E9 실패 시 무한 재요청·회전 시 이중 요청** — [WeeklyScheduleListFragment.java:129-135](../app/src/main/java/com/example/homeassistantapp/fragment/WeeklyScheduleListFragment.java#L129-L135)
   `ConnectionState`가 오류에서 `OK`로 전환될 때만이 아니라 `kind == OK && loadFailed` 전체에서 `load()`를 호출해, E9만 404/500으로 실패해 `OK`가 재발행되면 무한 요청과 Snackbar 반복이 생기고 회전 시에도 `onStart()`와 합쳐 2번 호출됩니다. 이전 상태가 비정상에서 `OK`로 바뀔 때만 재조회해야 합니다.

4. **[중간] (2) 늦게 도착한 옛 `load()` 실패가 최신 성공 상태를 덮어씀** — [WeeklyScheduleViewModel.java:129-133](../app/src/main/java/com/example/homeassistantapp/viewmodel/WeeklyScheduleViewModel.java#L129-L133)
   먼저 보낸 `load()`가 뒤이은 성공 응답(`lastApplied`) 이후에 실패로 도착해도 순번 검사 없이 `loadFailed.setValue(true)`를 덮어씁니다. `request >= lastApplied`일 때만 `loadFailed`를 갱신해야 합니다.

5. **[중간] (2) 프로세스 복원 직후 삭제 성공 시 전체 목록이 빈 목록으로 덮어써짐** — [WeeklyScheduleViewModel.java:194-200](../app/src/main/java/com/example/homeassistantapp/viewmodel/WeeklyScheduleViewModel.java#L194-L200)
   앱 복원 직후 `schedules.getValue() == null`인 상태에서 삭제가 성공하면 `onDeleted()`가 빈 리스트 `[]`로 `applyLocal(left)`를 호출해 다른 예약까지 사라진 것처럼 보이고 진행 중인 `load()`도 무시됩니다. `replace()`처럼 `schedules.getValue() == null`이면 `load()`를 호출해야 합니다.

6. **[중간] (2) 줄별 잠금(`pending`) 누락 및 토글·편집 동시 실행 시 잠금 충돌** — [WeeklyScheduleViewModel.java:157-170](../app/src/main/java/com/example/homeassistantapp/viewmodel/WeeklyScheduleViewModel.java#L157-L170), [WeeklyScheduleViewModel.java:359-362](../app/src/main/java/com/example/homeassistantapp/viewmodel/WeeklyScheduleViewModel.java#L359-L362), [WeeklyScheduleListFragment.java:83-85](../app/src/main/java/com/example/homeassistantapp/fragment/WeeklyScheduleListFragment.java#L83-L85)
   `schedules == null`일 때 `lockRow()`가 잠금을 걸지 않아 뒤로 나와 목록이 로드되면 수정/삭제 중인 줄을 토글할 수 있고, `onEdit`·`save`·`delete`가 `pending`을 확인하지 않아 토글과 편집이 겹치면 먼저 끝난 요청이 `setPending(id, null)`로 상대 잠금까지 풉니다. `lockRow`에 fallback 값을 두고 `onEdit`·`save`·`delete`에서도 해당 줄의 `pending` 여부를 확인해야 합니다.

7. **[중간] (2) `schedules` 갱신 시 꺼진 예약의 다음 실행 카드가 동기화되지 않음** — [WeeklyScheduleEditFragment.java:168](../app/src/main/java/com/example/homeassistantapp/fragment/WeeklyScheduleEditFragment.java#L168), [WeeklyScheduleEditFragment.java:200-202](../app/src/main/java/com/example/homeassistantapp/fragment/WeeklyScheduleEditFragment.java#L200-L202)
   `getSchedules()` 옵저버가 `cardEditDisabled`만 갱신하고 `render()`를 부르지 않아, 복원 후 `load()` 등으로 `isEnabled()`가 바뀌면 "꺼진 예약이에요"와 "다음 실행" 카드가 동시에 보이거나 둘 다 숨겨집니다. 옵저버에서 `render()`도 함께 호출해야 합니다.

8. **[낮음] (1) 상세 화면에서 배너 재시도로 연결 복구 시 예약 카드 미재조회** — [DeviceDetailFragment.java:133-137](../app/src/main/java/com/example/homeassistantapp/fragment/DeviceDetailFragment.java#L133-L137)
   총괄 결정 4번과 달리 `WeeklyScheduleListFragment`에만 연결 복구 시 재조회가 있고 `DeviceDetailFragment`에는 없어, 상세 예약 카드가 실패 상태일 때 배너 "다시 시도"로 연결이 돌아와도 자동 갱신되지 않습니다.

9. **[낮음] (4) 삭제 확인 문구와 `isEnabled()`의 최신 값 조회 방식 불일치** — [WeeklyScheduleEditFragment.java:253-259](../app/src/main/java/com/example/homeassistantapp/fragment/WeeklyScheduleEditFragment.java#L253-L259)
   같은 파일의 `isEnabled()`는 `viewModel.find(scheduleId)`를 우선 쓰고 인자로 fallback하지만 `confirmDelete()`는 `requireArguments()`만 읽어, 화면 진입 뒤 목록이 갱신된 경우 옛 값으로 삭제 확인 문구를 보입니다.

10. **[낮음] (5) `WeeklyScheduleTime.nextText(List, Instant)`의 중복 계산** — [WeeklyScheduleTime.java:46-57](../app/src/main/java/com/example/homeassistantapp/view/WeeklyScheduleTime.java#L46-L57)
    루프에서 이미 가장 이른 시각 `firstAt`을 계산했는데 56줄에서 `nextText(first.command, first.time, first.days, now)`를 호출해 `next()`를 한 번 더 계산합니다. `firstAt`을 바로 포맷하는 헬퍼를 공유하면 단순해집니다.

## 총괄 판단 (2026-12-23)

| 번호 | 판단 | 내용 |
|---|---|---|
| 1 | 반영 | 만들어진 예약 번호를 편집 화면 단위로 기억해, 다시 저장해도 수정으로 이어진다. 에뮬레이터에서 추가 요청 1번만 확인 |
| 2 | 반영 | 못 쓰게 된 목록으로 판단하지 않고 다시 받는다 |
| 3 | 반영 안 함 | 연결 상태는 값이 바뀔 때만 알려져 반복되지 않는다. 500 응답으로 재현해 반복 요청이 없음을 확인. 회전 때 조회가 1번 더 가는 것은 해가 없다 |
| 4 | 반영 | 늦게 온 옛 실패는 무시한다 |
| 5 | 반영 | 목록을 받기 전에 삭제가 끝나면 목록을 받는다 |
| 6 | 일부 반영 | 목록을 받기 전에도 줄을 잠근다. 기다리는 줄은 이미 어댑터가 누르지 못하게 하므로 나머지는 그대로 |
| 7, 8, 9 | 반영 | 다음 실행 카드 함께 갱신, 상세 카드도 연결 복구 때 재조회, 삭제 문구는 최신 값 |
| 10 | 반영 안 함 | 계산이 한 번 더 될 뿐 동작 문제가 아니다 |

2, 4, 5, 6, 7, 9번은 단위 테스트나 화면 재현 없이 코드로만 확인했다.

리뷰와 별도로 에뮬레이터에서 찾은 결함: 저장 한 번에 예약이 4개 생겼다. OkHttp가 끊긴 연결에서 추가 요청을 스스로 다시 보냈다. 본문을 한 번만 보내게 표시해(`toSingleSendBody`) 고쳤고 1개만 생기는 것을 확인했다.
