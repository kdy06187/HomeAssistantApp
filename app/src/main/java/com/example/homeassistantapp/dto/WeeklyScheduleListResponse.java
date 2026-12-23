package com.example.homeassistantapp.dto;

import com.google.gson.annotations.SerializedName;

import java.util.List;

/** 모든 기기의 예약. 삭제(숨김)한 기기의 예약은 빠져 있다. */
public class WeeklyScheduleListResponse {
    @SerializedName("schedules")
    public List<WeeklySchedule> schedules;
}
