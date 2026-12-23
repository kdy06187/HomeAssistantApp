package com.example.homeassistantapp.dto;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import org.junit.Test;

import java.io.IOException;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

import okhttp3.RequestBody;
import okio.Buffer;

// 서버 계약 키 이름과 null·false 직렬화를 고정한다.
public class WeeklyScheduleKeysTest {
    private final Gson gson = new Gson();

    @Test
    public void listResponse_readsAllScheduleFields() {
        WeeklyScheduleListResponse response = gson.fromJson(
                "{\"schedules\":[{\"scheduleId\":7,\"deviceId\":\"SN12345\",\"command\":\"OFF\","
                        + "\"time\":\"23:00\",\"days\":[\"MON\",\"WED\",\"FRI\"],\"enabled\":true,"
                        + "\"lastRunDate\":\"2026-12-22\",\"lastResult\":\"SUCCEEDED\"}]}",
                WeeklyScheduleListResponse.class);

        assertEquals(1, response.schedules.size());
        WeeklySchedule schedule = response.schedules.get(0);
        assertEquals(7L, schedule.scheduleId);
        assertEquals("SN12345", schedule.deviceId);
        assertEquals("OFF", schedule.command);
        assertEquals("23:00", schedule.time);
        assertEquals(Arrays.asList("MON", "WED", "FRI"), schedule.days);
        assertTrue(schedule.enabled);
        assertEquals("2026-12-22", schedule.lastRunDate);
        assertEquals("SUCCEEDED", schedule.lastResult);
    }

    @Test
    public void listResponse_readsNullFieldsAndEmptyList() {
        WeeklyScheduleListResponse withNulls = gson.fromJson(
                "{\"schedules\":[{\"scheduleId\":8,\"deviceId\":\"SN12345\",\"command\":\"ON\","
                        + "\"time\":\"07:30\",\"days\":[\"SAT\",\"SUN\"],\"enabled\":false,"
                        + "\"lastRunDate\":null,\"lastResult\":null}]}",
                WeeklyScheduleListResponse.class);
        WeeklySchedule schedule = withNulls.schedules.get(0);
        assertFalse(schedule.enabled);
        assertNull(schedule.lastRunDate);
        assertNull(schedule.lastResult);

        WeeklyScheduleListResponse empty = gson.fromJson("{\"schedules\":[]}", WeeklyScheduleListResponse.class);
        assertTrue(empty.schedules.isEmpty());

        WeeklyScheduleListResponse nullList = gson.fromJson("{\"schedules\":null}", WeeklyScheduleListResponse.class);
        assertNull(nullList.schedules);
    }

    @Test
    public void listResponse_ignoresSnakeCaseKeys() {
        WeeklyScheduleListResponse response = gson.fromJson(
                "{\"schedules\":[{\"schedule_id\":9,\"device_id\":\"SN12345\","
                        + "\"last_run_date\":\"2026-12-22\",\"last_result\":\"SUCCEEDED\"}]}",
                WeeklyScheduleListResponse.class);
        WeeklySchedule schedule = response.schedules.get(0);
        assertEquals(0L, schedule.scheduleId);
        assertNull(schedule.deviceId);
        assertNull(schedule.lastRunDate);
        assertNull(schedule.lastResult);
    }

    @Test
    public void deleteResponse_readsScheduleId() {
        DeleteWeeklyScheduleResponse response = gson.fromJson(
                "{\"scheduleId\":42}", DeleteWeeklyScheduleResponse.class);
        assertEquals(42L, response.scheduleId);
    }

    @Test
    public void request_serializesAllFiveKeysWithEnabledTrue() {
        WeeklyScheduleRequest request = new WeeklyScheduleRequest(
                "SN12345", "ON", "07:30", Arrays.asList("MON", "FRI"), true);
        JsonObject json = gson.fromJson(gson.toJson(request), JsonObject.class);

        assertEquals(expectedRequestKeys(), json.keySet());
        assertEquals("SN12345", json.get("deviceId").getAsString());
        assertEquals("ON", json.get("command").getAsString());
        assertEquals("07:30", json.get("time").getAsString());
        JsonArray days = json.getAsJsonArray("days");
        assertEquals(2, days.size());
        assertEquals("MON", days.get(0).getAsString());
        assertEquals("FRI", days.get(1).getAsString());
        assertTrue(json.get("enabled").getAsBoolean());
    }

    @Test
    public void request_serializesAllFiveKeysWithEnabledFalse() {
        WeeklyScheduleRequest request = new WeeklyScheduleRequest(
                "SN12345", "OFF", "23:00", Collections.singletonList("SUN"), false);
        JsonObject json = gson.fromJson(gson.toJson(request), JsonObject.class);

        assertEquals(expectedRequestKeys(), json.keySet());
        assertTrue(json.has("enabled"));
        assertFalse(json.get("enabled").getAsBoolean());
    }

    @Test
    public void withEnabled_keepsAllFiveKeysAndUpdatesEnabled() {
        WeeklySchedule schedule = gson.fromJson(
                "{\"scheduleId\":7,\"deviceId\":\"SN12345\",\"command\":\"OFF\","
                        + "\"time\":\"23:00\",\"days\":[\"MON\",\"WED\"],\"enabled\":true}",
                WeeklySchedule.class);
        WeeklyScheduleRequest toggled = WeeklyScheduleRequest.withEnabled(schedule, false);
        JsonObject json = gson.fromJson(gson.toJson(toggled), JsonObject.class);

        assertEquals(expectedRequestKeys(), json.keySet());
        assertEquals("SN12345", json.get("deviceId").getAsString());
        assertEquals("OFF", json.get("command").getAsString());
        assertEquals("23:00", json.get("time").getAsString());
        assertEquals(2, json.getAsJsonArray("days").size());
        assertFalse(json.get("enabled").getAsBoolean());
    }

    private static Set<String> expectedRequestKeys() {
        return new HashSet<>(Arrays.asList("deviceId", "command", "time", "days", "enabled"));
    }

    @Test
    public void singleSendBody_isOneShotAndKeepsJson() throws IOException {
        WeeklyScheduleRequest request = new WeeklyScheduleRequest(
                "SN12345", "OFF", "23:00", Arrays.asList("MON", "WED"), true);
        RequestBody body = request.toSingleSendBody();
        Buffer sent = new Buffer();
        body.writeTo(sent);

        // 연결이 끊겨도 OkHttp가 같은 추가 요청을 다시 보내지 않는 조건이다.
        assertTrue(body.isOneShot());
        assertEquals(sent.size(), body.contentLength());
        assertEquals(gson.toJson(request), sent.readUtf8());
    }
}
