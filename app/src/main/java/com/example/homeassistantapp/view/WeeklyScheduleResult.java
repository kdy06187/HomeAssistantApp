package com.example.homeassistantapp.view;

import java.time.DateTimeException;
import java.time.LocalDate;

/** 예약의 마지막 실행 결과 문구. 실행 뒤 예약을 고쳤을 수 있어 켜기·끄기는 말하지 않는다. */
public final class WeeklyScheduleResult {
    public final String text;
    /** 오류 색으로 보일지. */
    public final boolean failed;

    private WeeklyScheduleResult(String text, boolean failed) {
        this.text = text;
        this.failed = failed;
    }

    public static WeeklyScheduleResult of(String lastRunDate, String lastResult) {
        if (lastRunDate == null && lastResult == null) {
            return new WeeklyScheduleResult("아직 실행한 적 없어요", false);
        }
        String date = date(lastRunDate);
        boolean failed = lastResult != null && !"SUCCEEDED".equals(lastResult) && !"ACCEPTED".equals(lastResult);
        return new WeeklyScheduleResult((date == null ? "" : date + " · ") + describe(lastResult), failed);
    }

    private static String describe(String result) {
        if (result == null) return "실행했지만 결과를 알 수 없어요";
        switch (result) {
            case "SUCCEEDED": return "실행했어요";
            // 늦게 끝나는 명령이라 서버도 실제 결과를 모른다.
            case "ACCEPTED": return "명령을 보냈어요. 결과는 기기 상태에서 확인해 주세요";
            case "PC_AGENT_UNAVAILABLE": return "PC가 종료 신호를 받지 못해 끄지 않았어요";
            case "COMMAND_BLOCKED": return "기기가 명령을 막았어요. PC라면 이미 꺼져 있었을 수 있어요";
            case "DEVICE_UNREACHABLE": return "기기가 응답하지 않아 실행하지 못했어요";
            case "CANCELLED": return "서버가 꺼지면서 취소됐어요";
            default: return "실행하지 못했어요";
        }
    }

    private static String date(String iso) {
        if (iso == null) return null;
        try {
            LocalDate date = LocalDate.parse(iso);
            return date.getMonthValue() + "월 " + date.getDayOfMonth() + "일";
        } catch (DateTimeException e) {
            return null;
        }
    }
}
