package com.example.homeassistantapp.view;

import com.example.homeassistantapp.dto.WeeklySchedule;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 요일·시각 예약을 화면 글자로 바꾼다. */
public final class WeeklyScheduleLabel {
    public static final int LIMIT = 50;
    private static final int SHOW_TOTAL_FROM = 40;

    /** 서버에 보내는 요일 값. 월요일부터. */
    public static final List<String> DAYS = Collections.unmodifiableList(
            Arrays.asList("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN"));
    public static final List<String> WEEKDAYS = DAYS.subList(0, 5);
    public static final List<String> WEEKEND = DAYS.subList(5, 7);
    private static final String DAY_LETTERS = "월화수목금토일";

    private WeeklyScheduleLabel() {}

    /** 예: "매일", "평일", "주말", "월·수·금". */
    public static String days(Collection<String> days) {
        List<String> picked = inOrder(days);
        if (picked.equals(DAYS)) return "매일";
        if (picked.equals(WEEKDAYS)) return "평일";
        if (picked.equals(WEEKEND)) return "주말";
        StringBuilder text = new StringBuilder();
        for (String day : picked) {
            if (text.length() > 0) text.append("·");
            text.append(DAY_LETTERS.charAt(DAYS.indexOf(day)));
        }
        return text.toString();
    }

    /** 월요일부터 줄 세우고, 모르는 값과 중복은 뺀다. */
    public static List<String> inOrder(Collection<String> days) {
        List<String> result = new ArrayList<>(DAYS);
        result.retainAll(days == null ? Collections.<String>emptyList() : days);
        return result;
    }

    public static String command(String command) {
        return "OFF".equals(command) ? "끄기" : "켜기";
    }

    /** 이 기기의 예약만 시각 순서로. 아직 받지 못했으면(null) null. */
    public static List<WeeklySchedule> forDevice(List<WeeklySchedule> all, String deviceId) {
        if (all == null) return null;
        List<WeeklySchedule> result = new ArrayList<>();
        for (WeeklySchedule schedule : all) {
            if (deviceId.equals(schedule.deviceId)) result.add(schedule);
        }
        result.sort(Comparator.comparing((WeeklySchedule s) -> s.time == null ? "" : s.time)
                .thenComparingLong(s -> s.scheduleId));
        return result;
    }

    /** 예: "예약 3개 · 켜짐 2개". */
    public static String count(List<WeeklySchedule> schedules) {
        int enabled = 0;
        for (WeeklySchedule schedule : schedules) {
            if (schedule.enabled) enabled++;
        }
        return "예약 " + schedules.size() + "개 · " + (enabled == 0 ? "모두 꺼져 있어요" : "켜짐 " + enabled + "개");
    }

    public static String deleteMessage(String deviceName, WeeklySchedule schedule) {
        boolean hasName = deviceName != null && !deviceName.isEmpty();
        return (hasName ? "‘" + deviceName + "’의 " : "") + days(schedule.days) + " " + schedule.time + " "
                + command(schedule.command) + " 예약을 삭제할까요? 되돌릴 수 없어요.";
    }

    public static boolean isFull(List<WeeklySchedule> all) {
        return all != null && all.size() >= LIMIT;
    }

    /** 예: "전체 예약 42/50개". 여유가 많으면 null. 기기를 복구하면 50개를 넘을 수도 있다. */
    public static String total(List<WeeklySchedule> all) {
        return all == null || all.size() < SHOW_TOTAL_FROM ? null : "전체 예약 " + all.size() + "/" + LIMIT + "개";
    }

    /** 예약이 가득 찼을 때 어느 기기에 몇 개 있는지 알린다. names는 기기 ID별 이름. */
    public static String limitMessage(List<WeeklySchedule> all, Map<String, String> names) {
        String head = "예약은 모든 기기를 합해 " + LIMIT + "개까지 만들 수 있어요. ";
        String tail = "안 쓰는 예약을 지운 뒤 다시 추가해 주세요.";
        // 서버는 가득 찼다는데 받은 목록은 그보다 적으면 개수가 맞지 않으므로 말하지 않는다.
        if (!isFull(all)) return head + tail;
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (WeeklySchedule schedule : all) {
            String name = names.get(schedule.deviceId);
            counts.merge(name == null || name.isEmpty() ? "다른 기기" : name, 1, Integer::sum);
        }
        StringBuilder each = new StringBuilder();
        for (Map.Entry<String, Integer> entry : counts.entrySet()) {
            if (each.length() > 0) each.append(", ");
            each.append(entry.getKey()).append(" ").append(entry.getValue()).append("개");
        }
        return head + each + "가 있어요. " + tail;
    }
}
