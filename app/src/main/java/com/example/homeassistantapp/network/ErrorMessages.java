package com.example.homeassistantapp.network;

import retrofit2.Response;

/**
 * 실패 응답에서 보여 줄 문구. 오류 code별 앱 문구(무슨 일 + 어떻게)를 쓰고, code가 없거나 모르는 값이면
 * 상태코드별 문구를 쓴다. 서버 message는 말투가 다르고 할 일이 없어 화면에 쓰지 않는다.
 */
public final class ErrorMessages {
    private ErrorMessages() {}

    public static String describe(ApiError error) {
        String byCode = forCode(error.code);
        return byCode != null ? byCode : fallbackFor(error.httpCode);
    }

    /** errorBody를 읽으므로 응답당 한 번만 부른다. 분기도 해야 하면 ApiError.from을 먼저 쓴다. */
    public static String describe(Response<?> response) {
        return describe(ApiError.from(response));
    }

    /** 모르는 code면 null. 등록 작업(E8) 실패 code도 여기 있다. */
    public static String forCode(String code) {
        if (code == null) return null;
        switch (code) {
            case "INVALID_REQUEST": return "서버가 입력을 받지 않았어요. 입력한 값을 확인해 주세요.";
            case "UNSUPPORTED_OPERATION": return "이 기기에서는 할 수 없는 일이에요.";
            case "UNAUTHORIZED": return "API 토큰이 맞지 않아요. 설정에서 토큰을 확인해 주세요.";
            case "DEVICE_NOT_FOUND": return "등록되지 않았거나 삭제된 기기예요. 목록을 새로 고쳐 주세요.";
            case "JOB_NOT_FOUND": return "등록 진행 상황을 찾을 수 없어요. 기기 목록에서 추가됐는지 확인해 주세요.";
            case "NOT_FOUND": return "서버에서 찾을 수 없어요. 앱과 서버 버전을 확인해 주세요.";
            case "COMMAND_BLOCKED": return "기기 설정 때문에 지금은 할 수 없어요. 잠시 뒤 다시 시도해 주세요.";
            case "PC_AGENT_UNAVAILABLE": return "PC가 종료 신호를 받지 못해 끄지 않았어요. PC 상태를 확인하고 다시 시도해 주세요.";
            case "SCHEDULE_NOT_FOUND": return "이미 삭제된 예약이에요. 예약 목록을 새로 고쳐 주세요.";
            case "SCHEDULE_LIMIT": return "예약은 모든 기기를 합해 50개까지 만들 수 있어요. 안 쓰는 예약을 지운 뒤 다시 추가해 주세요.";
            case "COMMISSION_BUSY": return "다른 기기를 추가하는 중이에요. 끝난 뒤 다시 시도해 주세요.";
            case "PAYLOAD_TOO_LARGE": return "보낸 내용이 너무 커요. 입력을 줄여 주세요.";
            case "INTERNAL_ERROR": return "서버에 문제가 생겼어요. 잠시 뒤 다시 시도해 주세요.";
            case "DEVICE_UNREACHABLE": return "기기가 응답하지 않아요. 전원과 Wi-Fi를 확인해 주세요.";
            case "COMMISSION_FAILED": return "기기를 추가하지 못했어요. 기기 전원과 Wi-Fi(2.4GHz)를 확인하고 다시 시도해 주세요.";
            case "COMMISSION_TIMEOUT": return "기기 추가가 너무 오래 걸려 멈췄어요. 기기를 가까이 두고 다시 시도해 주세요.";
            case "CANCELLED": return "서버가 꺼지면서 추가가 취소됐어요. 서버가 켜진 뒤 다시 시도해 주세요.";
            case "ALREADY_REGISTERED": return "이미 추가된 기기예요. 기기 목록을 확인해 주세요.";
            default: return null;
        }
    }

    /** 본문이 없거나(413 등) 모르는 code일 때. */
    static String fallbackFor(int httpCode) {
        switch (httpCode) {
            case 400: return forCode("INVALID_REQUEST");
            case 401: return forCode("UNAUTHORIZED");
            case 404: return "찾을 수 없어요. 목록을 새로 고쳐 주세요.";
            case 409: return "지금은 처리할 수 없어요. 잠시 뒤 다시 시도해 주세요.";
            case 413: return forCode("PAYLOAD_TOO_LARGE");
            case 500: return forCode("INTERNAL_ERROR");
            case 502: return forCode("DEVICE_UNREACHABLE");
            default: return "알 수 없는 오류가 났어요(HTTP " + httpCode + "). 잠시 뒤 다시 시도해 주세요.";
        }
    }

    /** 401은 MainActivity가 토큰 안내를 한 번만 띄우므로, 요청마다 실패 안내를 띄우지 않는다. */
    public static boolean isUnauthorized(int httpCode) {
        return httpCode == 401;
    }
}
