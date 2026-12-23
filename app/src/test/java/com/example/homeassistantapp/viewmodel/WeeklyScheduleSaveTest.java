package com.example.homeassistantapp.viewmodel;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import com.example.homeassistantapp.dto.WeeklySchedule;
import com.example.homeassistantapp.dto.WeeklyScheduleRequest;
import com.example.homeassistantapp.network.ApiError;
import com.example.homeassistantapp.viewmodel.WeeklyScheduleSave.Outcome;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Set;

public class WeeklyScheduleSaveTest {
    private static WeeklySchedule schedule(
            long id, String deviceId, String command, String time, List<String> days, boolean enabled) {
        WeeklySchedule s = new WeeklySchedule();
        s.scheduleId = id;
        s.deviceId = deviceId;
        s.command = command;
        s.time = time;
        s.days = days;
        s.enabled = enabled;
        return s;
    }

    private static WeeklyScheduleRequest request(
            String deviceId, String command, String time, List<String> days, boolean enabled) {
        return new WeeklyScheduleRequest(deviceId, command, time, days, enabled);
    }

    private static ApiError apiError(int httpCode, String code) {
        return ApiError.parse(httpCode, "{\"error\":{\"code\":\"" + code + "\",\"message\":\"error\"}}");
    }

    @Test
    public void problemReturnsMessageWhenNoDaysSelected() {
        assertEquals("요일을 하나 이상 골라 주세요", WeeklyScheduleSave.problem(Collections.emptyList()));
    }

    @Test
    public void problemReturnsNullWhenAtLeastOneDaySelected() {
        assertNull(WeeklyScheduleSave.problem(Collections.singletonList("MON")));
    }

    @Test
    public void outcomeReturnsDoneWhenErrorIsNull() {
        assertEquals(Outcome.DONE, WeeklyScheduleSave.outcome(null));
    }

    @Test
    public void outcomeReturnsUnauthorizedOn401() {
        assertEquals(Outcome.UNAUTHORIZED, WeeklyScheduleSave.outcome(apiError(401, "UNAUTHORIZED")));
    }

    @Test
    public void outcomeDistinguishes404ErrorCodes() {
        assertEquals(Outcome.SCHEDULE_GONE, WeeklyScheduleSave.outcome(apiError(404, "SCHEDULE_NOT_FOUND")));
        assertEquals(Outcome.DEVICE_GONE, WeeklyScheduleSave.outcome(apiError(404, "DEVICE_NOT_FOUND")));
        assertEquals(Outcome.FAILED, WeeklyScheduleSave.outcome(apiError(404, "NOT_FOUND")));
    }

    @Test
    public void outcomeDistinguishes409ErrorCodes() {
        assertEquals(Outcome.LIMIT, WeeklyScheduleSave.outcome(apiError(409, "SCHEDULE_LIMIT")));
        assertEquals(Outcome.FAILED, WeeklyScheduleSave.outcome(apiError(409, "CONFLICT")));
    }

    @Test
    public void outcomeReturnsFailedOnOtherHttpErrors() {
        assertEquals(Outcome.FAILED, WeeklyScheduleSave.outcome(apiError(400, "INVALID_REQUEST")));
        assertEquals(Outcome.FAILED, WeeklyScheduleSave.outcome(apiError(500, "INTERNAL_ERROR")));
        assertEquals(Outcome.FAILED, WeeklyScheduleSave.outcome(ApiError.parse(413, null)));
        assertEquals(Outcome.FAILED, WeeklyScheduleSave.outcome(ApiError.parse(413, "")));
    }

    @Test
    public void withEnabledKeepsOtherFourFieldsAndChangesOnlyEnabled() {
        List<String> days = Arrays.asList("MON", "WED", "FRI");
        WeeklySchedule enabled = schedule(7L, "LAMP_1", "OFF", "23:00", days, true);

        WeeklyScheduleRequest disabledRequest = WeeklyScheduleRequest.withEnabled(enabled, false);
        assertEquals("LAMP_1", disabledRequest.deviceId);
        assertEquals("OFF", disabledRequest.command);
        assertEquals("23:00", disabledRequest.time);
        assertEquals(days, disabledRequest.days);
        assertFalse(disabledRequest.enabled);

        WeeklySchedule disabled = schedule(7L, "LAMP_1", "OFF", "23:00", days, false);
        WeeklyScheduleRequest enabledRequest = WeeklyScheduleRequest.withEnabled(disabled, true);
        assertEquals("LAMP_1", enabledRequest.deviceId);
        assertEquals("OFF", enabledRequest.command);
        assertEquals("23:00", enabledRequest.time);
        assertEquals(days, enabledRequest.days);
        assertTrue(enabledRequest.enabled);
    }

    @Test
    public void matchesIgnoresDayOrder() {
        WeeklySchedule s = schedule(1L, "LAMP_1", "ON", "07:00", Arrays.asList("FRI", "MON", "WED"), true);
        WeeklyScheduleRequest req = request("LAMP_1", "ON", "07:00", Arrays.asList("MON", "WED", "FRI"), true);
        assertTrue(WeeklyScheduleSave.matches(s, req));
    }

    @Test
    public void matchesReturnsFalseWhenAnyFieldDiffers() {
        WeeklyScheduleRequest req = request("LAMP_1", "ON", "07:00", Arrays.asList("MON", "TUE"), true);

        assertFalse(WeeklyScheduleSave.matches(
                schedule(1L, "LAMP_2", "ON", "07:00", Arrays.asList("MON", "TUE"), true), req));
        assertFalse(WeeklyScheduleSave.matches(
                schedule(1L, "LAMP_1", "OFF", "07:00", Arrays.asList("MON", "TUE"), true), req));
        assertFalse(WeeklyScheduleSave.matches(
                schedule(1L, "LAMP_1", "ON", "07:30", Arrays.asList("MON", "TUE"), true), req));
        assertFalse(WeeklyScheduleSave.matches(
                schedule(1L, "LAMP_1", "ON", "07:00", Arrays.asList("MON", "WED"), true), req));
        assertFalse(WeeklyScheduleSave.matches(
                schedule(1L, "LAMP_1", "ON", "07:00", Arrays.asList("MON", "TUE"), false), req));
    }

    @Test
    public void matchesReturnsFalseWhenScheduleIsNull() {
        WeeklyScheduleRequest req = request("LAMP_1", "ON", "07:00", Collections.singletonList("MON"), true);
        assertFalse(WeeklyScheduleSave.matches(null, req));
    }

    @Test
    public void findAddedIgnoresMatchingScheduleThatExistedBefore() {
        WeeklySchedule existing = schedule(10L, "LAMP_1", "ON", "07:00", Arrays.asList("MON", "FRI"), true);
        WeeklyScheduleRequest req = request("LAMP_1", "ON", "07:00", Arrays.asList("MON", "FRI"), true);
        Set<Long> idsBefore = WeeklyScheduleSave.ids(Collections.singletonList(existing));

        assertNull(WeeklyScheduleSave.findAdded(Collections.singletonList(existing), idsBefore, req));
    }

    @Test
    public void findAddedReturnsMatchingScheduleWithNewId() {
        WeeklySchedule other = schedule(10L, "LAMP_1", "OFF", "22:00", Collections.singletonList("SUN"), true);
        WeeklySchedule added = schedule(11L, "LAMP_1", "ON", "07:00", Arrays.asList("FRI", "MON"), true);
        WeeklyScheduleRequest req = request("LAMP_1", "ON", "07:00", Arrays.asList("MON", "FRI"), true);
        Set<Long> idsBefore = WeeklyScheduleSave.ids(Collections.singletonList(other));

        assertSame(added, WeeklyScheduleSave.findAdded(Arrays.asList(other, added), idsBefore, req));
    }

    @Test
    public void findAddedReturnsNullWhenNewIdHasDifferentContent() {
        WeeklySchedule existing = schedule(10L, "LAMP_1", "ON", "07:00", Collections.singletonList("MON"), true);
        WeeklySchedule differentNew = schedule(11L, "LAMP_1", "OFF", "07:00", Collections.singletonList("MON"), true);
        WeeklyScheduleRequest req = request("LAMP_1", "ON", "07:00", Collections.singletonList("MON"), true);
        Set<Long> idsBefore = WeeklyScheduleSave.ids(Collections.singletonList(existing));

        assertNull(WeeklyScheduleSave.findAdded(Arrays.asList(existing, differentNew), idsBefore, req));
    }

    @Test
    public void findAddedReturnsNewScheduleWhenOldAndNewBothMatch() {
        WeeklySchedule existing = schedule(10L, "LAMP_1", "ON", "07:00", Arrays.asList("MON", "FRI"), true);
        WeeklySchedule added = schedule(11L, "LAMP_1", "ON", "07:00", Arrays.asList("MON", "FRI"), true);
        WeeklyScheduleRequest req = request("LAMP_1", "ON", "07:00", Arrays.asList("MON", "FRI"), true);
        Set<Long> idsBefore = WeeklyScheduleSave.ids(Collections.singletonList(existing));

        assertSame(added, WeeklyScheduleSave.findAdded(Arrays.asList(existing, added), idsBefore, req));
    }

    @Test
    public void findReturnsMatchingScheduleById() {
        WeeklySchedule first = schedule(1L, "LAMP_1", "ON", "07:00", Collections.singletonList("MON"), true);
        WeeklySchedule second = schedule(2L, "LAMP_1", "OFF", "22:00", Collections.singletonList("MON"), false);

        assertSame(second, WeeklyScheduleSave.find(Arrays.asList(first, second), 2L));
    }

    @Test
    public void findReturnsNullWhenListIsNullOrIdMissing() {
        WeeklySchedule existing = schedule(1L, "LAMP_1", "ON", "07:00", Collections.singletonList("MON"), true);

        assertNull(WeeklyScheduleSave.find(null, 1L));
        assertNull(WeeklyScheduleSave.find(Collections.singletonList(existing), 99L));
    }
}
