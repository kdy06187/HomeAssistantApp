package com.example.homeassistantapp.viewmodel;

import com.example.homeassistantapp.dto.WeeklySchedule;
import com.example.homeassistantapp.dto.WeeklyScheduleRequest;
import com.example.homeassistantapp.network.ApiError;
import com.example.homeassistantapp.network.ErrorMessages;
import com.example.homeassistantapp.view.WeeklyScheduleLabel;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** 예약을 바꾸는 요청의 판단: 보내기 전 검사, 실패 종류, 응답을 받지 못했을 때 실제로 반영됐는지. */
public final class WeeklyScheduleSave {
    enum Outcome { DONE, SCHEDULE_GONE, DEVICE_GONE, LIMIT, UNAUTHORIZED, FAILED }

    private WeeklyScheduleSave() {}

    /** 보낼 수 없는 이유. 보내도 되면 null. */
    public static String problem(Collection<String> days) {
        return days.isEmpty() ? "요일을 하나 이상 골라 주세요" : null;
    }

    /** error는 성공이면 null. */
    static Outcome outcome(ApiError error) {
        if (error == null) return Outcome.DONE;
        if (ErrorMessages.isUnauthorized(error.httpCode)) return Outcome.UNAUTHORIZED;
        if (error.is("SCHEDULE_NOT_FOUND")) return Outcome.SCHEDULE_GONE;
        if (error.is("DEVICE_NOT_FOUND")) return Outcome.DEVICE_GONE;
        if (error.is("SCHEDULE_LIMIT")) return Outcome.LIMIT;
        return Outcome.FAILED;
    }

    static Set<Long> ids(List<WeeklySchedule> schedules) {
        Set<Long> ids = new HashSet<>();
        for (WeeklySchedule schedule : schedules) ids.add(schedule.scheduleId);
        return ids;
    }

    static WeeklySchedule find(List<WeeklySchedule> schedules, long scheduleId) {
        if (schedules == null) return null;
        for (WeeklySchedule schedule : schedules) {
            if (schedule.scheduleId == scheduleId) return schedule;
        }
        return null;
    }

    static boolean matches(WeeklySchedule schedule, WeeklyScheduleRequest request) {
        return schedule != null
                && request.deviceId.equals(schedule.deviceId)
                && request.command.equals(schedule.command)
                && request.time.equals(schedule.time)
                && request.enabled == schedule.enabled
                && WeeklyScheduleLabel.inOrder(request.days).equals(WeeklyScheduleLabel.inOrder(schedule.days));
    }

    /**
     * 추가 요청의 응답을 받지 못했을 때, 새 목록에서 그 요청으로 생긴 예약을 찾는다. 없으면 null.
     * 원래 있던 똑같은 예약을 새것으로 착각하지 않게 보내기 전 번호를 뺀다.
     */
    static WeeklySchedule findAdded(List<WeeklySchedule> now, Set<Long> idsBefore, WeeklyScheduleRequest request) {
        for (WeeklySchedule schedule : now) {
            if (!idsBefore.contains(schedule.scheduleId) && matches(schedule, request)) return schedule;
        }
        return null;
    }
}
