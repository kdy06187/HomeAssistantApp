1. **(2) 버그·경계값 실수** — [ForceOffDialog.java:29-35](../app/src/main/java/com/example/homeassistantapp/fragment/ForceOffDialog.java#L29-L35) (심각도: 중간)
   `show()`와 `dismissAllowingStateLoss()`([43줄](../app/src/main/java/com/example/homeassistantapp/fragment/ForceOffDialog.java#L43))가 비동기 커밋이라, 이전 창 제거 커밋 전 다른 기기 409가 오면 `findFragmentByTag`가 기존 창을 반환해 새 창이 누락되고 `waiting`이 고착되며, 반대로 연속 409 시 `show()` 커밋 전 중복 표시될 수 있습니다.

2. **(2) 버그·경계값 실수** — [ForceOffConfirmation.java:28-30](../app/src/main/java/com/example/homeassistantapp/viewmodel/ForceOffConfirmation.java#L28-L30) (심각도: 중간)
   `confirm()`과 달리 `cancel()`이 `deviceId`를 대조하지 않고 `waiting`을 무조건 비우며([DeviceViewModel.java:228-231](../app/src/main/java/com/example/homeassistantapp/viewmodel/DeviceViewModel.java#L228-L231)), 이전 창의 지연된 취소 콜백이 새로 대기 중인 다른 기기의 확인 상태를 지울 수 있습니다.

3. **(2) 버그·경계값 실수** — [ForceOffConfirmation.java:17-19](../app/src/main/java/com/example/homeassistantapp/viewmodel/ForceOffConfirmation.java#L17-L19) (심각도: 낮음)
   `request == null` 또는 `request.deviceId == null`이면 `waiting.deviceId`에 `null`이 저장돼 이후 `ask()`·`confirm()`에서 NPE가 나고, 같은 기기가 이미 대기 중일 때도 `true`를 반환해 [DeviceViewModel.java:250](../app/src/main/java/com/example/homeassistantapp/viewmodel/DeviceViewModel.java#L250)이 `forceOffPrompt.setValue()`를 중복 호출합니다.

4. **(2) 버그·경계값 실수** — [ForceOffDialog.java:42-44](../app/src/main/java/com/example/homeassistantapp/fragment/ForceOffDialog.java#L42-L44) (심각도: 낮음)
   프로세스 복원 시 `onStart()`의 `super.onStart()`(`mDialog.show()`)가 실행된 뒤에야 `ON_START`로 `LiveData` 옵저버가 호출되므로, 대기 상태가 없는 복원 창이 한 프레임 깜빡였다 닫힙니다.

(1) 요구사항·'총괄 결정'과 다른 동작, (3) 보안·데이터 손실 위험, (4) 기존 코드 패턴과 어긋난 곳, (5) 더 단순하게 쓸 수 있는 곳: 이상 없음.

## 총괄 판단 (2026-12-22, gemini-4-neon-high)
4건 모두 반영하지 않는다. 어느 경우에도 확인 없이 `force: true`가 나가지 않는다.
1. 창을 닫는 순간(메인 스레드 메시지 하나 사이)에 다른 PC의 409가 겹쳐야 생긴다. 이때도 요청은 나가지 않고, 같은 기기를 다시 끄거나 화면을 회전하면 창이 뜬다. 같은 기기 연속 409는 제어 중 잠금 때문에 겹치지 않는다.
2. 취소 콜백은 열린 창에서 사용자가 눌렀을 때만 오고, 한 번에 창 하나만 기다린다. 잘못 지워져도 요청을 보내지 않는 쪽이다.
3. `deviceId`는 서버 목록에서 온 값이라 null이 아니고 요청은 앱 안에서만 만든다. 같은 기기의 재질문은 중복 표시 검사로 막힌다.
4. 프로세스가 복원된 드문 경우에 창이 잠깐 보였다 닫힌다. 동작에는 영향이 없다.
