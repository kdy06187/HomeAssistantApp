package com.example.homeassistantapp.view;

import com.example.homeassistantapp.dto.Device;

import java.util.List;

/** 서버가 받아 두고 나중에 실행할 명령(202 예약)을 칩에 어떻게 보일지. 시각은 부팅 뒤 경과 ms. */
public final class ScheduleLabel {
    private ScheduleLabel() {}

    /** 남은 초(올림, 0 아래로 내려가지 않음). 0.2초 남으면 1초. */
    public static long secondsLeft(long dueAtMs, long nowMs) {
        long ms = dueAtMs - nowMs;
        return ms <= 0 ? 0 : (ms + 999) / 1000;
    }

    /** 예: "약 38초 뒤 꺼짐". 예정 시각이 지났는데 아직 확인 전이면 "꺼지는 중…". */
    public static String chipText(String command, long dueAtMs, long nowMs) {
        boolean off = "OFF".equals(command);
        long left = secondsLeft(dueAtMs, nowMs);
        if (left == 0) return off ? "꺼지는 중…" : "켜지는 중…";
        return "약 " + left + "초 뒤 " + (off ? "꺼짐" : "켜짐");
    }

    /** TalkBack용. 1초마다 바뀌면 시끄러우므로 10초 단위(올림)로만 바뀐다. */
    public static String description(String command, long dueAtMs, long nowMs) {
        boolean off = "OFF".equals(command);
        long left = secondsLeft(dueAtMs, nowMs);
        if (left == 0) return off ? "꺼지는 중" : "켜지는 중";
        long rounded = (left + 9) / 10 * 10;
        return (off ? "꺼짐" : "켜짐") + " 예약, 약 " + rounded + "초 남음";
    }

    /** 목록에 예약된 기기가 하나라도 있으면 true(1초 갱신을 켤지 정할 때). */
    public static boolean anyScheduled(List<Device> devices) {
        if (devices == null) return false;
        for (Device device : devices) {
            if (device != null && device.getScheduledCommand() != null) return true;
        }
        return false;
    }
}
