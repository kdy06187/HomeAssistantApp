package com.example.homeassistantapp.view;

import android.os.SystemClock;

import com.example.homeassistantapp.dto.Device;

import java.util.List;
import java.util.Locale;

/** 홈 타일 하나에 보일 값. Android 없이 기기 값만으로 정해 단위 테스트한다. */
public final class HomeTile {
    public static final String NO_VALUE = "–";

    public final String name;
    public final boolean pairing;
    public final String chipText;
    /** TalkBack이 읽을 칩 설명. 예약 중에는 10초 단위로만 바뀐다. */
    public final String chipDescription;
    public final DeviceStateLabel.Tone tone;
    public final boolean switchVisible;
    public final boolean switchChecked;
    public final boolean switchEnabled;
    public final boolean showsRefresh;
    /** 상세 상태 카드 아래 안내(오프라인·알 수 없음일 때만). 없으면 null. */
    public final String hintText;
    public final boolean showsPower;
    public final String powerText;
    public final String metaText;
    public final boolean opensDetail;
    /** 1칸 또는 2칸(한 줄 전체). */
    public final int span;
    /** 추이선 자리를 보일지. 선 값은 따로 받는다. */
    public final boolean showsTrend;

    private HomeTile(Device device, TileConfig config, long nowMs) {
        name = device.getName();
        TileConfig shown = config.effectiveFor(device.getType());
        pairing = DeviceOrder.isPairing(device);
        DeviceStateLabel.Kind kind = DeviceStateLabel.kindOf(device.getState());
        boolean matter = "MATTER".equals(device.getType());

        if (pairing) {
            chipText = "등록 중…";
            chipDescription = chipText;
            tone = DeviceStateLabel.Tone.OFF;
            switchVisible = false;
            switchChecked = false;
            switchEnabled = false;
            showsRefresh = false;
            hintText = null;
            showsPower = false;
            powerText = NO_VALUE;
            metaText = "";
            opensDetail = false;
            span = 1;
            showsTrend = false;
            return;
        }

        String pending = device.getPendingCommand();
        String scheduled = device.getScheduledCommand();
        if (pending != null) {
            // 응답이 올 때까지 사용자가 고른 위치에 두고 잠근다(되돌아갔다 다시 바뀌는 깜빡임 방지).
            chipText = "ON".equals(pending) ? "켜는 중…" : "끄는 중…";
            chipDescription = chipText;
            tone = DeviceStateLabel.Tone.WARNING;
            switchChecked = "ON".equals(pending);
            switchEnabled = false;
        } else if (scheduled != null && (kind == DeviceStateLabel.Kind.ON || kind == DeviceStateLabel.Kind.OFF)) {
            // 예약된 쪽에 스위치를 두고, 반대로 누르면 반대 명령으로 예약을 취소한다.
            chipText = ScheduleLabel.chipText(scheduled, device.getScheduledDueAtMs(), nowMs);
            chipDescription = ScheduleLabel.description(scheduled, device.getScheduledDueAtMs(), nowMs);
            tone = DeviceStateLabel.Tone.WARNING;
            switchChecked = "ON".equals(scheduled);
            switchEnabled = true;
        } else {
            chipText = kind.text;
            chipDescription = chipText;
            tone = kind.tone;
            switchChecked = kind == DeviceStateLabel.Kind.ON;
            switchEnabled = kind.canToggle;
        }
        switchVisible = true;
        boolean offline = kind == DeviceStateLabel.Kind.OFFLINE;
        boolean unknown = kind == DeviceStateLabel.Kind.UNKNOWN;
        // 오프라인도 기기에 직접 다시 물을 수 있게 한다.
        showsRefresh = pending == null && (offline || unknown);
        if (pending != null) hintText = null;
        else if (offline) hintText = "기기가 응답하지 않아요. 전원과 Wi-Fi를 확인한 뒤 새로고침해 주세요.";
        else if (unknown) hintText = "상태를 확인하지 못했어요. 새로고침을 눌러 다시 확인해 주세요.";
        else hintText = null;
        showsPower = matter && shown.power;
        powerText = matter && kind == DeviceStateLabel.Kind.ON ? watts(device.getActivePowerW()) : NO_VALUE;
        if (kind == DeviceStateLabel.Kind.OFFLINE) {
            metaText = "기기 응답 없음";
        } else if (matter && shown.total) {
            metaText = "누적 " + kwh(device.getTotalEnergyKwh());
        } else {
            metaText = "";
        }
        opensDetail = true;
        span = shown.span;
        showsTrend = matter && shown.trend;
    }

    /** 꾸미기 설정 없이(기본값) 만든다. 상세 화면처럼 타일 모양과 상관없는 곳에서 쓴다. */
    public static HomeTile of(Device device) {
        return of(device, TileConfig.DEFAULT);
    }

    public static HomeTile of(Device device, TileConfig config) {
        // 예약이 있을 때만 시계를 읽는다(단위 테스트는 시각을 직접 넘긴다).
        long now = device.getScheduledCommand() == null ? 0L : SystemClock.elapsedRealtime();
        return of(device, config, now);
    }

    public static HomeTile of(Device device, TileConfig config, long nowMs) {
        return new HomeTile(device, config == null ? TileConfig.DEFAULT : config, nowMs);
    }

    /** 목록을 받았는데 기기가 하나도 없을 때만 빈 화면. 아직 못 받았으면(null) 빈 화면을 보이지 않는다. */
    public static boolean isEmptyHome(List<Device> devices) {
        return devices != null && devices.isEmpty();
    }

    static String watts(Double value) {
        return value == null ? NO_VALUE : String.format(Locale.ROOT, "%.1f W", value);
    }

    public static String kwh(Double value) {
        return value == null ? NO_VALUE : String.format(Locale.ROOT, "%.2f kWh", value);
    }
}
