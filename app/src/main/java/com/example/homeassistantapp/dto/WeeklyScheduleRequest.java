package com.example.homeassistantapp.dto;

import com.google.gson.annotations.SerializedName;

import java.util.List;

/** 예약 추가·수정 본문. 수정은 전체 교체라 바꾸지 않는 값도 모두 보낸다. */
public class WeeklyScheduleRequest {
    @SerializedName("deviceId")
    public final String deviceId;
    @SerializedName("command")
    public final String command;
    @SerializedName("time")
    public final String time;
    @SerializedName("days")
    public final List<String> days;
    @SerializedName("enabled")
    public final boolean enabled;

    public WeeklyScheduleRequest(String deviceId, String command, String time, List<String> days, boolean enabled) {
        this.deviceId = deviceId;
        this.command = command;
        this.time = time;
        this.days = days;
        this.enabled = enabled;
    }

    /** 켜고 끄기만 바꾼 요청. */
    public static WeeklyScheduleRequest withEnabled(WeeklySchedule schedule, boolean enabled) {
        return new WeeklyScheduleRequest(schedule.deviceId, schedule.command, schedule.time, schedule.days, enabled);
    }
}
