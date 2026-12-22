package com.example.homeassistantapp.viewmodel;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import com.example.homeassistantapp.network.ApiError;

import org.junit.Test;

public class ControlOutcomeTest {

    private static ApiError error(int httpCode, String code) {
        return ApiError.parse(httpCode, "{\"error\":{\"code\":\"" + code + "\",\"message\":\"m\"}}");
    }

    @Test
    public void successCodes() {
        assertEquals(ControlOutcome.DONE, ControlOutcome.of(200, null));
        assertEquals(ControlOutcome.ACCEPTED, ControlOutcome.of(202, null));
    }

    @Test
    public void contractFailures() {
        assertEquals(ControlOutcome.BLOCKED, ControlOutcome.of(409, error(409, "COMMAND_BLOCKED")));
        assertEquals(ControlOutcome.PC_AGENT_UNAVAILABLE, ControlOutcome.of(409, error(409, "PC_AGENT_UNAVAILABLE")));
        assertEquals(ControlOutcome.UNREACHABLE, ControlOutcome.of(502, error(502, "DEVICE_UNREACHABLE")));
        assertEquals(ControlOutcome.DEVICE_GONE, ControlOutcome.of(404, error(404, "DEVICE_NOT_FOUND")));
        assertEquals(ControlOutcome.FAILED, ControlOutcome.of(400, error(400, "INVALID_REQUEST")));
        assertEquals(ControlOutcome.FAILED, ControlOutcome.of(401, error(401, "UNAUTHORIZED")));
        assertEquals(ControlOutcome.FAILED, ControlOutcome.of(500, error(500, "INTERNAL_ERROR")));
    }

    @Test
    public void conflictWithoutPcAgentCode_isBlocked() {
        assertEquals(ControlOutcome.BLOCKED, ControlOutcome.of(409, error(409, "UNKNOWN_CONFLICT")));
        assertEquals(ControlOutcome.BLOCKED, ControlOutcome.of(409, ApiError.parse(409, "")));
        assertEquals(ControlOutcome.BLOCKED, ControlOutcome.of(409, null));
    }

    @Test
    public void notFoundWithoutDeviceCode_isPlainFailure() {
        // 경로 404(NOT_FOUND)나 본문 없는 404는 기기가 사라졌다는 뜻이 아니다.
        assertEquals(ControlOutcome.FAILED, ControlOutcome.of(404, error(404, "NOT_FOUND")));
        assertEquals(ControlOutcome.FAILED, ControlOutcome.of(404, ApiError.parse(404, "")));
    }

    @Test
    public void bodyMissing_502StillUnreachable() {
        assertEquals(ControlOutcome.UNREACHABLE, ControlOutcome.of(502, ApiError.parse(502, null)));
    }

    @Test
    public void onlyUnreachable_showsOffline() {
        assertEquals("OFFLINE", ControlOutcome.UNREACHABLE.failedState());
        assertNull(ControlOutcome.BLOCKED.failedState());
        assertNull(ControlOutcome.PC_AGENT_UNAVAILABLE.failedState());
        assertNull(ControlOutcome.DEVICE_GONE.failedState());
        assertNull(ControlOutcome.FAILED.failedState());
    }

    @Test
    public void acceptedMessage() {
        assertEquals("‘작업 컴퓨터’를 약 45초 뒤 끌게요. 그 전에 다시 켜면 취소돼요.",
                ControlOutcome.acceptedMessage("작업 컴퓨터", "OFF", 45, false));
        assertEquals("‘거실 전등’을 약 3초 뒤 켤게요.", ControlOutcome.acceptedMessage("거실 전등", "ON", 3, false));
        assertEquals("기기를 잠시 뒤 끌게요. 그 전에 다시 켜면 취소돼요.", ControlOutcome.acceptedMessage(null, "OFF", null, false));
        assertEquals("명령을 받았어요. 잠시 뒤 실행돼요.", ControlOutcome.acceptedMessage("PC", null, null, false));
    }

    @Test
    public void acceptedMessage_sameCommandAgain_showsRemaining() {
        assertEquals("이미 끄기로 했어요. 약 20초 남았어요.", ControlOutcome.acceptedMessage("PC", "OFF", 20, true));
        assertEquals("이미 켜기로 했어요. 잠시 뒤 실행돼요.", ControlOutcome.acceptedMessage("PC", "ON", null, true));
    }
}
