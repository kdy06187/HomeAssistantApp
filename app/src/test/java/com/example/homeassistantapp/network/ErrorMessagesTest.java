package com.example.homeassistantapp.network;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import okhttp3.MediaType;
import okhttp3.ResponseBody;
import retrofit2.Response;

public class ErrorMessagesTest {

    private static Response<Object> errorResponse(int code, String body) {
        return Response.error(code, ResponseBody.create(MediaType.get("application/json"), body));
    }

    private static final String[] CONTRACT_CODES = {
            "INVALID_REQUEST", "UNSUPPORTED_OPERATION", "UNAUTHORIZED", "DEVICE_NOT_FOUND", "JOB_NOT_FOUND",
            "NOT_FOUND", "COMMAND_BLOCKED", "PC_AGENT_UNAVAILABLE", "SCHEDULE_NOT_FOUND", "SCHEDULE_LIMIT",
            "COMMISSION_BUSY", "PAYLOAD_TOO_LARGE", "INTERNAL_ERROR", "DEVICE_UNREACHABLE",
            "COMMISSION_FAILED", "COMMISSION_TIMEOUT", "CANCELLED", "ALREADY_REGISTERED"};

    @Test
    public void describe_usesAppTextByCode_notServerMessage() {
        assertEquals("기기 설정 때문에 지금은 할 수 없어요. 잠시 뒤 다시 시도해 주세요.", ErrorMessages.describe(errorResponse(409,
                "{\"error\":{\"code\":\"COMMAND_BLOCKED\",\"message\":\"기기 드라이버가 명령을 막았습니다.\"}}")));
    }

    @Test
    public void everyContractCode_hasPoliteText() {
        int withAction = 0;
        for (String code : CONTRACT_CODES) {
            String text = ErrorMessages.forCode(code);
            assertTrue(code, text != null && !text.contains("니다"));
            if (text.contains("주세요")) withAction++;
        }
        // "이 기기에서는 할 수 없는 일이에요."만 사용자가 할 일이 없다.
        assertEquals(CONTRACT_CODES.length - 1, withAction);
    }

    @Test
    public void describe_withoutCode_usesStatusFallback() {
        assertEquals("보낸 내용이 너무 커요. 입력을 줄여 주세요.", ErrorMessages.describe(errorResponse(413, "")));
        assertEquals("기기가 응답하지 않아요. 전원과 Wi-Fi를 확인해 주세요.",
                ErrorMessages.describe(errorResponse(502, "{\"error\":{\"code\":\"DEVICE_UNREACHABLE\"}}")));
        assertEquals("서버에 문제가 생겼어요. 잠시 뒤 다시 시도해 주세요.", ErrorMessages.describe(errorResponse(500, "oops")));
        // 모르는 code는 상태코드 문구로
        assertEquals("찾을 수 없어요. 목록을 새로 고쳐 주세요.",
                ErrorMessages.describe(ApiError.parse(404, "{\"error\":{\"code\":\"NEW_CODE\",\"message\":\"x\"}}")));
    }

    @Test
    public void unknownStatus_mentionsHttpCode() {
        assertEquals("알 수 없는 오류가 났어요(HTTP 503). 잠시 뒤 다시 시도해 주세요.",
                ErrorMessages.describe(errorResponse(503, "")));
    }

    @Test
    public void everyContractStatus_hasFallback() {
        int[] codes = {400, 401, 404, 409, 413, 500, 502};
        for (int code : codes) {
            assertFalse(String.valueOf(code), ErrorMessages.fallbackFor(code).contains("HTTP"));
        }
    }

    @Test
    public void onlyCode401_isUnauthorized() {
        assertTrue(ErrorMessages.isUnauthorized(401));
        assertFalse(ErrorMessages.isUnauthorized(400));
        assertFalse(ErrorMessages.isUnauthorized(403));
        assertFalse(ErrorMessages.isUnauthorized(200));
    }
}
