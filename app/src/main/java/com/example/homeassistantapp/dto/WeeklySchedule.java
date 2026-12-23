package com.example.homeassistantapp.dto;

import com.google.gson.annotations.SerializedName;

import java.util.List;

/** 서버가 요일·시각에 맞춰 실행하는 예약 한 건. 끄기 뒤 45초 대기(ScheduledCommands)와는 다르다. */
public class WeeklySchedule {
    @SerializedName("scheduleId")
    public long scheduleId;
    @SerializedName("deviceId")
    public String deviceId;
    @SerializedName("command")
    public String command;
    // "HH:MM", 항상 +09:00
    @SerializedName("time")
    public String time;
    @SerializedName("days")
    public List<String> days;
    @SerializedName("enabled")
    public boolean enabled;
    // 마지막으로 실행한 날(+09:00). 실행 전이면 null
    @SerializedName("lastRunDate")
    public String lastRunDate;
    @SerializedName("lastResult")
    public String lastResult;
}
