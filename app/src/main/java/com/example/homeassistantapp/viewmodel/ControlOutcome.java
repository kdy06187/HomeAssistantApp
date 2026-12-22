package com.example.homeassistantapp.viewmodel;

import com.example.homeassistantapp.network.ApiError;

/** 제어 응답을 화면 동작 단위로 나눈다. 상태코드와 오류 code만 본다. */
public enum ControlOutcome {
    /** 200: 바로 실행됨 */
    DONE,
    /** 202: 접수, delaySeconds 뒤 실행 */
    ACCEPTED,
    /** 409 COMMAND_BLOCKED: 드라이버가 막음 */
    BLOCKED,
    /** 409 PC_AGENT_UNAVAILABLE: PC가 종료 신호를 받지 못해 전원을 그대로 둠 */
    PC_AGENT_UNAVAILABLE,
    /** 502 DEVICE_UNREACHABLE: 서버가 OFFLINE으로 기록함 */
    UNREACHABLE,
    /** 404 DEVICE_NOT_FOUND: 없는·숨긴 기기 */
    DEVICE_GONE,
    /** 그 외 실패(400, 401, 500 등) */
    FAILED;

    public static ControlOutcome of(int httpCode, ApiError error) {
        if (httpCode == 202) return ACCEPTED;
        if (httpCode >= 200 && httpCode < 300) return DONE;
        if (httpCode == 409 && error != null && error.is("PC_AGENT_UNAVAILABLE")) return PC_AGENT_UNAVAILABLE;
        if (httpCode == 409) return BLOCKED;
        if (httpCode == 502) return UNREACHABLE;
        if (httpCode == 404 && error != null && error.is("DEVICE_NOT_FOUND")) return DEVICE_GONE;
        return FAILED;
    }

    /**
     * 202 안내 문구. 예: "‘PC’를 약 45초 뒤 끌게요. 그 전에 다시 켜면 취소돼요."
     * repeated는 같은 명령이 이미 예약돼 있던 경우(서버가 남은 초를 준다).
     */
    public static String acceptedMessage(String deviceName, String pendingCommand, Integer delaySeconds, boolean repeated) {
        boolean known = delaySeconds != null && delaySeconds >= 0;
        boolean off = "OFF".equals(pendingCommand);
        boolean on = "ON".equals(pendingCommand);
        if (repeated && (off || on)) {
            return "이미 " + (off ? "끄기로" : "켜기로") + " 했어요. "
                    + (known ? "약 " + delaySeconds + "초 남았어요." : "잠시 뒤 실행돼요.");
        }
        String when = known ? "약 " + delaySeconds + "초 뒤" : "잠시 뒤";
        if (!off && !on) return "명령을 받았어요. " + when + " 실행돼요.";
        boolean hasName = deviceName != null && !deviceName.isEmpty();
        String target = hasName ? "‘" + deviceName + "’" + ControlFailure.objectParticle(deviceName) : "기기를";
        // 대기 중인 OFF는 ON으로 취소된다. 반대 경우는 서버가 약속하지 않아 말하지 않는다.
        return target + " " + when + (off ? " 끌게요. 그 전에 다시 켜면 취소돼요." : " 켤게요.");
    }

    /** 실패했을 때 보여 줄 상태. null이면 요청 전 상태로 되돌린다. */
    public String failedState() {
        return this == UNREACHABLE ? "OFFLINE" : null;
    }
}
