package com.example.homeassistantapp.alert;

import com.example.homeassistantapp.alert.AlertState.DeviceRecord;
import com.example.homeassistantapp.dto.Device;

import java.time.DateTimeException;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** 언제 알리고 언제 지울지 정한다. AlertState를 고치고, 할 일을 돌려준다. */
public final class OfflineAlertRules {
    private static final long MINUTE_MS = 60_000L;
    static final long OFFLINE_LIMIT_MS = 30 * MINUTE_MS;
    /** 이만큼 떨어진 두 번의 확인을 서로 다른 확인으로 본다(서버 실패, 기기 복구). */
    static final long MIN_GAP_MS = 10 * MINUTE_MS;
    static final long MAX_FAILURE_GAP_MS = 120 * MINUTE_MS;
    private static final int FAILURES_TO_NOTIFY = 2;

    private OfflineAlertRules() {}

    public static List<AlertAction> onDevices(AlertState state, List<Device> devices, long nowMs) {
        List<AlertAction> actions = new ArrayList<>();
        Set<String> listedIds = new HashSet<>();
        for (Device device : devices) {
            if (device == null || device.id == null) continue;
            listedIds.add(device.id);
            if ("OFFLINE".equals(device.state)) {
                onOffline(state, device, nowMs, actions);
            } else if ("ON".equals(device.state) || "OFF".equals(device.state)) {
                onOnline(state, device.id, nowMs, actions);
            }
        }
        removeUnlisted(state, listedIds, actions);
        return actions;
    }

    public static List<AlertAction> onServerFailure(AlertState state, long nowMs) {
        List<AlertAction> actions = new ArrayList<>();
        boolean consecutive = false;
        if (state.lastServerFailureAt != null) {
            long gap = nowMs - state.lastServerFailureAt;
            // 확인이 가끔 붙어서 실행되고 서버 재부팅도 몇 분 걸려서, 너무 가까운 실패는 세지 않는다.
            if (gap >= 0 && gap < MIN_GAP_MS) return actions;
            consecutive = gap >= MIN_GAP_MS && gap <= MAX_FAILURE_GAP_MS;
        }
        state.serverFailures = consecutive ? state.serverFailures + 1 : 1;
        state.lastServerFailureAt = nowMs;

        if (state.serverFailures >= FAILURES_TO_NOTIFY && !state.serverNotified) {
            state.serverNotified = true;
            actions.add(AlertAction.notifyServer());
        }
        return actions;
    }

    public static List<AlertAction> onServerReached(AlertState state) {
        List<AlertAction> actions = new ArrayList<>();
        if (state.serverNotified) actions.add(AlertAction.clearServer());
        state.serverFailures = 0;
        state.lastServerFailureAt = null;
        state.serverNotified = false;
        return actions;
    }

    private static void onOffline(AlertState state, Device device, long nowMs, List<AlertAction> actions) {
        DeviceRecord record = state.devices.get(device.id);
        if (record == null) {
            record = new DeviceRecord();
            state.devices.put(device.id, record);
        }
        // 앱이 못 본 사이에 복구됐다 다시 끊겼을 수 있어, 저장한 값보다 서버가 알려 준 시각을 믿는다.
        Long reported = parseOfflineSince(device.offlineSince, nowMs);
        if (reported != null) {
            record.since = reported;
        } else if (record.since == null) {
            record.since = nowMs;
        }
        record.onlineAt = null;

        if (!record.notified && nowMs - record.since > OFFLINE_LIMIT_MS) {
            record.notified = true;
            actions.add(AlertAction.notifyDevice(device.id, device.name));
        }
    }

    private static void onOnline(AlertState state, String deviceId, long nowMs, List<AlertAction> actions) {
        DeviceRecord record = state.devices.get(deviceId);
        if (record == null) return;
        if (!record.notified) {
            state.devices.remove(deviceId);
            return;
        }
        record.since = null;
        // 서버가 재시작한 직후에는 끊긴 기기도 잠깐 OFF로 보인다. 한 번만 보고 복구로 여기지 않는다.
        if (record.onlineAt == null || nowMs < record.onlineAt) {
            record.onlineAt = nowMs;
        } else if (nowMs - record.onlineAt >= MIN_GAP_MS) {
            state.devices.remove(deviceId);
            actions.add(AlertAction.clearDevice(deviceId));
        }
    }

    private static void removeUnlisted(AlertState state, Set<String> listedIds, List<AlertAction> actions) {
        Iterator<Map.Entry<String, DeviceRecord>> records = state.devices.entrySet().iterator();
        while (records.hasNext()) {
            Map.Entry<String, DeviceRecord> entry = records.next();
            if (listedIds.contains(entry.getKey())) continue;
            if (entry.getValue().notified) actions.add(AlertAction.clearDevice(entry.getKey()));
            records.remove();
        }
    }

    /** 값이 없거나 읽을 수 없거나 미래면 null. */
    private static Long parseOfflineSince(String text, long nowMs) {
        if (text == null) return null;
        try {
            long parsed = OffsetDateTime.parse(text).toInstant().toEpochMilli();
            return parsed <= nowMs ? parsed : null;
        } catch (DateTimeException | ArithmeticException e) {
            return null;
        }
    }
}
