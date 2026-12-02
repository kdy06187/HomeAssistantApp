package com.example.homeassistantapp.view;

import android.os.SystemClock;

import com.example.homeassistantapp.dto.Device;

/** 기기 탭 목록 한 줄에 보일 값. */
public final class DeviceRow {
    public final String name;
    public final String typeLabel;
    public final String chipText;
    public final String chipDescription;
    public final DeviceStateLabel.Tone tone;
    public final boolean pairing;
    /** 삭제·순서 바꾸기·상세 열기. 등록 중 임시 항목은 모두 막는다. */
    public final boolean editable;

    private DeviceRow(Device device, long nowMs) {
        name = device.getName();
        typeLabel = typeLabel(device.getType());
        pairing = DeviceOrder.isPairing(device);
        if (pairing) {
            chipText = "등록 중…";
            chipDescription = chipText;
            tone = DeviceStateLabel.Tone.OFF;
        } else {
            // 칩은 홈 타일과 같은 규칙(요청 중·예약 포함)을 쓴다.
            HomeTile tile = HomeTile.of(device, TileConfig.DEFAULT, nowMs);
            chipText = tile.chipText;
            chipDescription = tile.chipDescription;
            tone = tile.tone;
        }
        editable = !pairing;
    }

    public static DeviceRow of(Device device) {
        long now = device.getScheduledCommand() == null ? 0L : SystemClock.elapsedRealtime();
        return new DeviceRow(device, now);
    }

    public static DeviceRow of(Device device, long nowMs) {
        return new DeviceRow(device, nowMs);
    }

    static String typeLabel(String type) {
        if ("MATTER".equals(type)) return "Matter";
        if ("TCP_DIY".equals(type)) return "직접 연결 기기";
        return type == null ? "" : type;
    }
}
