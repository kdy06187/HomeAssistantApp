package com.example.homeassistantapp.viewmodel;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;

/** 기기 삭제 전 확인 문구와 삭제 뒤 복구 안내 문구. 기록 보관 기간은 서버가 준 날짜를 쓴다. */
public final class DeleteNotice {
    private DeleteNotice() {}

    public static String confirmMessage(String deviceName) {
        boolean hasName = deviceName != null && !deviceName.isEmpty();
        return (hasName ? "‘" + deviceName + "’ 기기를" : "이 기기를") + " 삭제할까요?\n"
                + "기기와의 연결도 끊겨서, 다시 쓰려면 처음부터 다시 추가해야 해요. 사용 기록은 90일 동안 보관돼요.\n"
                + "이 기기의 예약도 멈춰요. 다시 추가해 기록을 이어받으면 예약도 다시 실행돼요.";
    }

    /** restorableUntil(UTC ISO 8601)을 폰 시간대의 날짜로 보인다. 없거나 읽을 수 없으면 "90일 안에". */
    public static String deletedMessage(String deviceName, String restorableUntil, ZoneId zone) {
        boolean hasName = deviceName != null && !deviceName.isEmpty();
        String head = hasName
                ? "‘" + deviceName + "’" + ControlFailure.objectParticle(deviceName) + " 삭제했어요."
                : "기기를 삭제했어요.";
        LocalDate until = parseDate(restorableUntil, zone);
        String when = until == null ? "90일 안에"
                : until.getYear() + "년 " + until.getMonthValue() + "월 " + until.getDayOfMonth() + "일까지";
        return head + " " + when + " 다시 추가하면 기록을 이어받아요.";
    }

    static LocalDate parseDate(String iso, ZoneId zone) {
        if (iso == null || iso.isEmpty()) return null;
        try {
            return Instant.parse(iso).atZone(zone).toLocalDate();
        } catch (DateTimeParseException e) {
            return null;
        }
    }
}
