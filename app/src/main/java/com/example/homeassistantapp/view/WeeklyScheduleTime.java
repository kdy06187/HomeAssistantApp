package com.example.homeassistantapp.view;

import com.example.homeassistantapp.dto.WeeklySchedule;

import java.time.DateTimeException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Collection;
import java.util.List;
import java.util.Locale;

/** 예약의 다음 실행 시각. 휴대폰 시간대와 상관없이 서버가 쓰는 +09:00으로 계산한다. */
public final class WeeklyScheduleTime {
    private static final ZoneOffset SERVER_OFFSET = ZoneOffset.ofHours(9);
    private static final String DAY_LETTERS = "월화수목금토일";

    private WeeklyScheduleTime() {}

    /** now보다 뒤인 첫 실행 시각(+09:00). 요일이 없거나 시각을 읽을 수 없으면 null. */
    public static LocalDateTime next(String time, Collection<String> days, Instant now) {
        LocalTime at = parse(time);
        if (at == null || days == null) return null;
        LocalDateTime current = LocalDateTime.ofInstant(now, SERVER_OFFSET);
        // 오늘 시각이 이미 지났으면 다음 주 같은 요일까지 봐야 해서 8일을 본다.
        for (int i = 0; i <= 7; i++) {
            LocalDate date = current.toLocalDate().plusDays(i);
            LocalDateTime candidate = date.atTime(at);
            String day = WeeklyScheduleLabel.DAYS.get(date.getDayOfWeek().getValue() - 1);
            if (days.contains(day) && candidate.isAfter(current)) return candidate;
        }
        return null;
    }

    /** 예: "다음 실행: 내일 07:30 켜기". 계산할 수 없으면 null. */
    public static String nextText(String command, String time, Collection<String> days, Instant now) {
        LocalDateTime next = next(time, days, now);
        return next == null ? null : "다음 실행: " + when(next, now) + " " + WeeklyScheduleLabel.command(command);
    }

    /** 켜진 예약 가운데 가장 먼저 실행할 것. 없으면 null. */
    public static String nextText(List<WeeklySchedule> schedules, Instant now) {
        WeeklySchedule first = null;
        LocalDateTime firstAt = null;
        for (WeeklySchedule schedule : schedules) {
            LocalDateTime at = schedule.enabled ? next(schedule.time, schedule.days, now) : null;
            if (at != null && (firstAt == null || at.isBefore(firstAt))) {
                first = schedule;
                firstAt = at;
            }
        }
        return first == null ? null : nextText(first.command, first.time, first.days, now);
    }

    /** 휴대폰 시간대가 예약 시각의 기준과 다르면 true. */
    public static boolean phoneDiffers(ZoneId phoneZone, Instant now) {
        return !phoneZone.getRules().getOffset(now).equals(SERVER_OFFSET);
    }

    /** 읽을 수 없으면 null. */
    public static LocalTime parse(String time) {
        if (time == null) return null;
        try {
            return LocalTime.parse(time);
        } catch (DateTimeException e) {
            return null;
        }
    }

    public static String format(int hour, int minute) {
        // 휴대폰 언어가 아랍어여도 서버가 읽는 숫자로 보낸다.
        return String.format(Locale.ROOT, "%02d:%02d", hour, minute);
    }

    private static String when(LocalDateTime next, Instant now) {
        LocalDate today = LocalDateTime.ofInstant(now, SERVER_OFFSET).toLocalDate();
        long daysLeft = ChronoUnit.DAYS.between(today, next.toLocalDate());
        String date = daysLeft == 0 ? "오늘" : daysLeft == 1 ? "내일"
                : next.getMonthValue() + "월 " + next.getDayOfMonth() + "일("
                + DAY_LETTERS.charAt(next.getDayOfWeek().getValue() - 1) + ")";
        return date + " " + format(next.getHour(), next.getMinute());
    }
}
