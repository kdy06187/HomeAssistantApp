package com.example.homeassistantapp.view;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.example.homeassistantapp.dto.WeeklySchedule;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class WeeklyScheduleLabelTest {

    @Test
    public void days_formatsEverydayWeekdaysWeekendAndMixed() {
        assertEquals("매일", WeeklyScheduleLabel.days(
                Arrays.asList("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN")));
        assertEquals("평일", WeeklyScheduleLabel.days(
                Arrays.asList("MON", "TUE", "WED", "THU", "FRI")));
        assertEquals("주말", WeeklyScheduleLabel.days(Arrays.asList("SAT", "SUN")));
        assertEquals("월·수·금", WeeklyScheduleLabel.days(Arrays.asList("MON", "WED", "FRI")));
        assertEquals("목", WeeklyScheduleLabel.days(Collections.singletonList("THU")));
        assertEquals("", WeeklyScheduleLabel.days(Collections.<String>emptyList()));
        assertEquals("", WeeklyScheduleLabel.days(null));
    }

    @Test
    public void days_normalizesShuffledDuplicatesAndUnknownValues() {
        assertEquals("매일", WeeklyScheduleLabel.days(
                Arrays.asList("SUN", "FRI", "WED", "MON", "SAT", "THU", "TUE")));
        assertEquals("평일", WeeklyScheduleLabel.days(
                Arrays.asList("FRI", "WED", "MON", "THU", "TUE")));
        assertEquals("주말", WeeklyScheduleLabel.days(Arrays.asList("SUN", "SAT")));
        assertEquals("월·수·일", WeeklyScheduleLabel.days(
                Arrays.asList("SUN", "MON", "UNKNOWN", "MON", "WED")));
        assertEquals(Arrays.asList("MON", "WED", "SUN"), WeeklyScheduleLabel.inOrder(
                Arrays.asList("SUN", "MON", "UNKNOWN", "MON", "WED")));
    }

    @Test
    public void command_formatsOnAndOff() {
        assertEquals("켜기", WeeklyScheduleLabel.command("ON"));
        assertEquals("끄기", WeeklyScheduleLabel.command("OFF"));
    }

    @Test
    public void forDevice_excludesOtherDevicesAndSortsByTimeThenId() {
        assertNull(WeeklyScheduleLabel.forDevice(null, "DEV_A"));

        List<WeeklySchedule> all = Arrays.asList(
                schedule(15, "DEV_A", "ON", "07:30", true),
                schedule(1, "DEV_B", "OFF", "06:00", true),
                schedule(2, "DEV_A", "OFF", "23:00", true),
                schedule(3, "DEV_A", "ON", "07:30", false),
                schedule(20, "DEV_A", "ON", "00:00", true),
                schedule(9, "DEV_A", "OFF", "07:30", true),
                schedule(4, "DEV_C", "ON", "00:00", true));

        List<WeeklySchedule> filtered = WeeklyScheduleLabel.forDevice(all, "DEV_A");
        assertEquals(5, filtered.size());
        assertEquals(20L, filtered.get(0).scheduleId);
        assertEquals(3L, filtered.get(1).scheduleId);
        assertEquals(9L, filtered.get(2).scheduleId);
        assertEquals(15L, filtered.get(3).scheduleId);
        assertEquals(2L, filtered.get(4).scheduleId);
    }

    @Test
    public void count_formatsEnabledCountAndAllDisabled() {
        List<WeeklySchedule> mixed = Arrays.asList(
                schedule(1, "DEV_A", "ON", "07:00", true),
                schedule(2, "DEV_A", "OFF", "23:00", true),
                schedule(3, "DEV_A", "ON", "12:00", false));
        assertEquals("예약 3개 · 켜짐 2개", WeeklyScheduleLabel.count(mixed));

        List<WeeklySchedule> allOff = Arrays.asList(
                schedule(1, "DEV_A", "ON", "07:00", false),
                schedule(2, "DEV_A", "OFF", "23:00", false));
        assertEquals("예약 2개 · 모두 꺼져 있어요", WeeklyScheduleLabel.count(allOff));
    }

    @Test
    public void deleteMessage_formatsWithAndWithoutDeviceName() {
        WeeklySchedule weekdayOn = schedule(1, "DEV_A", "ON", "07:30", true);
        weekdayOn.days = Arrays.asList("FRI", "MON", "TUE", "WED", "THU");
        assertEquals("‘거실 전등’의 평일 07:30 켜기 예약을 삭제할까요? 되돌릴 수 없어요.",
                WeeklyScheduleLabel.deleteMessage("거실 전등", weekdayOn));

        WeeklySchedule weekendOff = schedule(2, "DEV_A", "OFF", "23:00", true);
        weekendOff.days = Arrays.asList("SAT", "SUN");
        assertEquals("주말 23:00 끄기 예약을 삭제할까요? 되돌릴 수 없어요.",
                WeeklyScheduleLabel.deleteMessage(null, weekendOff));
        assertEquals("주말 23:00 끄기 예약을 삭제할까요? 되돌릴 수 없어요.",
                WeeklyScheduleLabel.deleteMessage("", weekendOff));
    }

    @Test
    public void totalAndIsFull_followBoundaries39_40_50_52() {
        assertNull(WeeklyScheduleLabel.total(null));
        assertFalse(WeeklyScheduleLabel.isFull(null));

        List<WeeklySchedule> n39 = repeat("DEV_A", 39);
        assertNull(WeeklyScheduleLabel.total(n39));
        assertFalse(WeeklyScheduleLabel.isFull(n39));

        List<WeeklySchedule> n40 = repeat("DEV_A", 40);
        assertEquals("전체 예약 40/50개", WeeklyScheduleLabel.total(n40));
        assertFalse(WeeklyScheduleLabel.isFull(n40));

        List<WeeklySchedule> n50 = repeat("DEV_A", 50);
        assertEquals("전체 예약 50/50개", WeeklyScheduleLabel.total(n50));
        assertTrue(WeeklyScheduleLabel.isFull(n50));

        // 삭제한 기기를 복구하면 전체 개수가 50개를 넘을 수 있다.
        List<WeeklySchedule> n52 = repeat("DEV_A", 52);
        assertEquals("전체 예약 52/50개", WeeklyScheduleLabel.total(n52));
        assertTrue(WeeklyScheduleLabel.isFull(n52));
    }

    @Test
    public void limitMessage_listsPerDeviceCountsAtAndAboveLimit() {
        Map<String, String> names = new HashMap<>();
        names.put("DEV_1", "거실 전등");
        names.put("DEV_2", "PC");

        List<WeeklySchedule> exactLimit = new ArrayList<>();
        exactLimit.addAll(repeat("DEV_1", 20));
        exactLimit.addAll(repeat("DEV_2", 30));
        assertEquals(
                "예약은 모든 기기를 합해 50개까지 만들 수 있어요. 거실 전등 20개, PC 30개가 있어요. 안 쓰는 예약을 지운 뒤 다시 추가해 주세요.",
                WeeklyScheduleLabel.limitMessage(exactLimit, names));

        List<WeeklySchedule> overLimit = new ArrayList<>(exactLimit);
        overLimit.addAll(repeat("DEV_UNKNOWN", 2));
        assertEquals(
                "예약은 모든 기기를 합해 50개까지 만들 수 있어요. 거실 전등 20개, PC 30개, 다른 기기 2개가 있어요. 안 쓰는 예약을 지운 뒤 다시 추가해 주세요.",
                WeeklyScheduleLabel.limitMessage(overLimit, names));
    }

    @Test
    public void limitMessage_omitsCountsWhenBelowLimitOrNull() {
        Map<String, String> names = Collections.singletonMap("DEV_1", "거실 전등");
        String expected = "예약은 모든 기기를 합해 50개까지 만들 수 있어요. 안 쓰는 예약을 지운 뒤 다시 추가해 주세요.";

        assertEquals(expected, WeeklyScheduleLabel.limitMessage(repeat("DEV_1", 39), names));
        assertEquals(expected, WeeklyScheduleLabel.limitMessage(repeat("DEV_1", 40), names));
        assertEquals(expected, WeeklyScheduleLabel.limitMessage(null, names));
    }

    private static WeeklySchedule schedule(long id, String deviceId, String command, String time, boolean enabled) {
        WeeklySchedule schedule = new WeeklySchedule();
        schedule.scheduleId = id;
        schedule.deviceId = deviceId;
        schedule.command = command;
        schedule.time = time;
        schedule.days = Collections.singletonList("MON");
        schedule.enabled = enabled;
        return schedule;
    }

    private static List<WeeklySchedule> repeat(String deviceId, int count) {
        List<WeeklySchedule> list = new ArrayList<>(count);
        for (int i = 1; i <= count; i++) {
            list.add(schedule(i, deviceId, "ON", "07:00", true));
        }
        return list;
    }
}
