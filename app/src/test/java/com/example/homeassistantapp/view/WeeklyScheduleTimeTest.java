package com.example.homeassistantapp.view;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.example.homeassistantapp.dto.WeeklySchedule;

import org.junit.Test;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

public class WeeklyScheduleTimeTest {
    private static final ZoneOffset KST = ZoneOffset.ofHours(9);

    @Test
    public void next_todayRemainingTime_returnsToday() {
        // 2026-12-23은 수요일
        Instant now = kst(2026, 12, 23, 7, 0, 0);
        assertEquals(LocalDateTime.of(2026, 12, 23, 23, 0),
                WeeklyScheduleTime.next("23:00", Collections.singletonList("WED"), now));
        assertEquals("다음 실행: 오늘 23:00 끄기",
                WeeklyScheduleTime.nextText("OFF", "23:00", Collections.singletonList("WED"), now));
    }

    @Test
    public void next_sameMinute_skipsCurrentOccurrence() {
        Instant exactMinute = kst(2026, 12, 23, 7, 30, 0);
        Instant midMinute = kst(2026, 12, 23, 7, 30, 45);

        assertEquals(LocalDateTime.of(2026, 12, 30, 7, 30),
                WeeklyScheduleTime.next("07:30", Collections.singletonList("WED"), exactMinute));
        assertEquals(LocalDateTime.of(2026, 12, 30, 7, 30),
                WeeklyScheduleTime.next("07:30", Collections.singletonList("WED"), midMinute));
        assertEquals(LocalDateTime.of(2026, 12, 24, 7, 30),
                WeeklyScheduleTime.next("07:30", Arrays.asList("WED", "THU"), exactMinute));
        assertEquals("다음 실행: 내일 07:30 켜기",
                WeeklyScheduleTime.nextText("ON", "07:30", Arrays.asList("WED", "THU"), exactMinute));
    }

    @Test
    public void next_passedTimeOnSameWeekday_returnsNextWeek() {
        Instant now = kst(2026, 12, 23, 8, 0, 0);
        assertEquals(LocalDateTime.of(2026, 12, 30, 7, 30),
                WeeklyScheduleTime.next("07:30", Collections.singletonList("WED"), now));
        assertEquals("다음 실행: 12월 30일(수) 07:30 켜기",
                WeeklyScheduleTime.nextText("ON", "07:30", Collections.singletonList("WED"), now));
    }

    @Test
    public void next_handlesMidnightAnd2359() {
        Instant midnightWed = kst(2026, 12, 23, 0, 0, 0);
        assertEquals(LocalDateTime.of(2026, 12, 30, 0, 0),
                WeeklyScheduleTime.next("00:00", Collections.singletonList("WED"), midnightWed));
        assertEquals(LocalDateTime.of(2026, 12, 24, 0, 0),
                WeeklyScheduleTime.next("00:00", Collections.singletonList("THU"), midnightWed));

        Instant wedMorning = kst(2026, 12, 23, 10, 0, 0);
        assertEquals(LocalDateTime.of(2026, 12, 28, 0, 0),
                WeeklyScheduleTime.next("00:00", Collections.singletonList("MON"), wedMorning));
        assertEquals("다음 실행: 12월 28일(월) 00:00 켜기",
                WeeklyScheduleTime.nextText("ON", "00:00", Collections.singletonList("MON"), wedMorning));

        Instant before2359 = kst(2026, 12, 23, 23, 58, 59);
        assertEquals(LocalDateTime.of(2026, 12, 23, 23, 59),
                WeeklyScheduleTime.next("23:59", Collections.singletonList("WED"), before2359));
        assertEquals("다음 실행: 오늘 23:59 끄기",
                WeeklyScheduleTime.nextText("OFF", "23:59", Collections.singletonList("WED"), before2359));

        Instant at2359 = kst(2026, 12, 23, 23, 59, 0);
        assertEquals(LocalDateTime.of(2026, 12, 30, 23, 59),
                WeeklyScheduleTime.next("23:59", Collections.singletonList("WED"), at2359));
        assertEquals(LocalDateTime.of(2026, 12, 24, 0, 0),
                WeeklyScheduleTime.next("00:00", Collections.singletonList("THU"), at2359));
    }

    @Test
    public void next_crossesMonthEndAndYearEnd() {
        // 2026-11-30은 월요일, 2026-12-01은 화요일
        Instant monthEnd = kst(2026, 11, 30, 23, 30, 0);
        assertEquals(LocalDateTime.of(2026, 12, 1, 0, 0),
                WeeklyScheduleTime.next("00:00", Collections.singletonList("TUE"), monthEnd));
        assertEquals("다음 실행: 내일 00:00 켜기",
                WeeklyScheduleTime.nextText("ON", "00:00", Collections.singletonList("TUE"), monthEnd));
        assertEquals("다음 실행: 12월 2일(수) 07:00 켜기",
                WeeklyScheduleTime.nextText("ON", "07:00", Collections.singletonList("WED"), monthEnd));

        // 2026-12-31은 목요일, 2027-01-01은 금요일
        Instant yearEnd = kst(2026, 12, 31, 23, 30, 0);
        assertEquals(LocalDateTime.of(2027, 1, 1, 0, 0),
                WeeklyScheduleTime.next("00:00", Collections.singletonList("FRI"), yearEnd));
        assertEquals("다음 실행: 내일 00:00 켜기",
                WeeklyScheduleTime.nextText("ON", "00:00", Collections.singletonList("FRI"), yearEnd));
        assertEquals("다음 실행: 1월 2일(토) 09:00 켜기",
                WeeklyScheduleTime.nextText("ON", "09:00", Collections.singletonList("SAT"), yearEnd));
    }

    @Test
    public void nextText_listExcludesDisabledAndPicksEarliest() {
        Instant now = kst(2026, 12, 23, 10, 0, 0);
        List<WeeklySchedule> schedules = Arrays.asList(
                schedule("ON", "11:00", Collections.singletonList("WED"), false),
                schedule("ON", "07:30", Collections.singletonList("THU"), true),
                schedule("OFF", "23:00", Collections.singletonList("WED"), true));
        assertEquals("다음 실행: 오늘 23:00 끄기", WeeklyScheduleTime.nextText(schedules, now));

        List<WeeklySchedule> allDisabled = Arrays.asList(
                schedule("ON", "11:00", Collections.singletonList("WED"), false),
                schedule("OFF", "23:00", Collections.singletonList("WED"), false));
        assertNull(WeeklyScheduleTime.nextText(allDisabled, now));
        assertNull(WeeklyScheduleTime.nextText(Collections.<WeeklySchedule>emptyList(), now));
    }

    @Test
    public void next_usesKoreaDateWhenUtcDateDiffers() {
        // UTC는 12월 23일 수요일 16:00이지만 한국은 12월 24일 목요일 01:00
        Instant utcWedKstThu = Instant.parse("2026-12-23T16:00:00Z");
        assertEquals(LocalDateTime.of(2026, 12, 24, 7, 0),
                WeeklyScheduleTime.next("07:00", Collections.singletonList("THU"), utcWedKstThu));
        assertEquals("다음 실행: 오늘 07:00 켜기",
                WeeklyScheduleTime.nextText("ON", "07:00", Collections.singletonList("THU"), utcWedKstThu));
        assertEquals(LocalDateTime.of(2026, 12, 30, 23, 0),
                WeeklyScheduleTime.next("23:00", Collections.singletonList("WED"), utcWedKstThu));

        // UTC는 2026-12-31이지만 한국은 2027-01-01 금요일 00:30
        Instant utc2026Kst2027 = Instant.parse("2026-12-31T15:30:00Z");
        assertEquals(LocalDateTime.of(2027, 1, 1, 7, 0),
                WeeklyScheduleTime.next("07:00", Collections.singletonList("FRI"), utc2026Kst2027));
        assertEquals("다음 실행: 오늘 07:00 켜기",
                WeeklyScheduleTime.nextText("ON", "07:00", Collections.singletonList("FRI"), utc2026Kst2027));
    }

    @Test
    public void next_ignoresJvmDefaultTimeZone() {
        Instant now = Instant.parse("2026-12-23T16:00:00Z");
        TimeZone original = TimeZone.getDefault();
        try {
            for (String zone : Arrays.asList("UTC", "America/New_York", "Asia/Seoul")) {
                TimeZone.setDefault(TimeZone.getTimeZone(zone));
                assertEquals(LocalDateTime.of(2026, 12, 24, 7, 0),
                        WeeklyScheduleTime.next("07:00", Collections.singletonList("THU"), now));
                assertEquals("다음 실행: 오늘 07:00 켜기",
                        WeeklyScheduleTime.nextText("ON", "07:00", Collections.singletonList("THU"), now));
            }
        } finally {
            TimeZone.setDefault(original);
        }
    }

    @Test
    public void phoneDiffers_comparesPhoneZoneAgainstKoreaOffset() {
        Instant winter = Instant.parse("2026-12-23T10:00:00Z");
        Instant summer = Instant.parse("2026-07-01T10:00:00Z");

        assertFalse(WeeklyScheduleTime.phoneDiffers(ZoneId.of("Asia/Seoul"), winter));
        assertFalse(WeeklyScheduleTime.phoneDiffers(ZoneId.of("Asia/Seoul"), summer));
        assertFalse(WeeklyScheduleTime.phoneDiffers(ZoneId.of("Asia/Tokyo"), winter));
        assertFalse(WeeklyScheduleTime.phoneDiffers(ZoneId.of("Asia/Tokyo"), summer));
        assertTrue(WeeklyScheduleTime.phoneDiffers(ZoneId.of("UTC"), winter));
        assertTrue(WeeklyScheduleTime.phoneDiffers(ZoneId.of("UTC"), summer));
        assertTrue(WeeklyScheduleTime.phoneDiffers(ZoneId.of("America/New_York"), winter));
        assertTrue(WeeklyScheduleTime.phoneDiffers(ZoneId.of("America/New_York"), summer));
    }

    @Test
    public void parseAndFormat_handleInvalidInputAndNonLatinLocale() {
        Instant now = kst(2026, 12, 23, 10, 0, 0);
        assertNull(WeeklyScheduleTime.next(null, Collections.singletonList("WED"), now));
        assertNull(WeeklyScheduleTime.next("25:00", Collections.singletonList("WED"), now));
        assertNull(WeeklyScheduleTime.next("07:30", null, now));
        assertNull(WeeklyScheduleTime.next("07:30", Collections.<String>emptyList(), now));

        Locale original = Locale.getDefault();
        try {
            Locale.setDefault(new Locale("ar"));
            assertEquals("07:05", WeeklyScheduleTime.format(7, 5));
        } finally {
            Locale.setDefault(original);
        }
    }

    private static Instant kst(int year, int month, int day, int hour, int minute, int second) {
        return LocalDateTime.of(year, month, day, hour, minute, second).toInstant(KST);
    }

    private static WeeklySchedule schedule(String command, String time, List<String> days, boolean enabled) {
        WeeklySchedule schedule = new WeeklySchedule();
        schedule.command = command;
        schedule.time = time;
        schedule.days = days;
        schedule.enabled = enabled;
        return schedule;
    }
}
