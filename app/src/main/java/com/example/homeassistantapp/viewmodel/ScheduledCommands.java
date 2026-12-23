package com.example.homeassistantapp.viewmodel;

import com.example.homeassistantapp.dto.Device;
import com.example.homeassistantapp.view.DeviceOrder;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 서버가 202로 받아 두고 나중에 실행할 명령(예: PC 끄기 45초 뒤). 요청 중(PendingStates)과 달리
 * 응답은 이미 받았고 실행을 기다리는 중이다. 시각은 부팅 뒤 경과 시간(ms)이라 폰 시계를 바꿔도 흔들리지 않는다.
 */
final class ScheduledCommands {
    static final class Entry {
        final String command;
        final long dueAtMs;

        Entry(String command, long dueAtMs) {
            this.command = command;
            this.dueAtMs = dueAtMs;
        }
    }

    private final Map<String, Entry> entries = new HashMap<>();

    /** delaySeconds가 없거나 음수면 알려진 가장 긴 지연을 가정한다(확인 시각과 같은 값). */
    Entry put(String deviceId, String command, Integer delaySeconds, long nowMs) {
        int seconds = delaySeconds == null || delaySeconds < 0 ? PowerOffRecheck.FALLBACK_DELAY_SECONDS : delaySeconds;
        Entry entry = new Entry(command, nowMs + seconds * 1000L);
        entries.put(deviceId, entry);
        return entry;
    }

    Entry get(String deviceId) {
        return entries.get(deviceId);
    }

    void clear(String deviceId) {
        entries.remove(deviceId);
    }

    void clearAll() {
        entries.clear();
    }

    boolean isEmpty() {
        return entries.isEmpty();
    }

    /** 새로 받은 목록의 기기에 예약을 붙이고, 목록에서 사라진 기기의 예약은 버린다. */
    void carryOver(List<Device> fresh) {
        if (fresh == null) return;
        Set<String> present = new HashSet<>();
        for (Device device : fresh) {
            if (device == null || device.getId() == null || DeviceOrder.isPairing(device)) continue;
            present.add(device.getId());
            Entry entry = entries.get(device.getId());
            if (entry != null) device.setScheduled(entry.command, entry.dueAtMs);
        }
        entries.keySet().retainAll(present);
    }

    /** 확인한 상태가 예약과 반대면 true(예: OFF 예약인데 아직 ON). 서버 종료 등으로 조용히 취소된 경우다. */
    static boolean missed(String command, String confirmedState) {
        if ("OFF".equals(command)) return "ON".equals(confirmedState);
        if ("ON".equals(command)) return "OFF".equals(confirmedState);
        return false;
    }

    /** 예: "‘PC’가 아직 켜져 있어요. 끄기가 취소됐을 수 있어요." */
    static String missedMessage(String deviceName, String command) {
        boolean hasName = deviceName != null && !deviceName.isEmpty();
        String who = hasName ? "‘" + deviceName + "’" + ControlFailure.subjectParticle(deviceName) : "기기가";
        return who + " 아직 " + ("OFF".equals(command) ? "켜져" : "꺼져") + " 있어요. "
                + ("OFF".equals(command) ? "끄기" : "켜기") + "가 취소됐을 수 있어요.";
    }

    /** 예약 중 반대 명령이 바로 성공했을 때. */
    static String cancelledMessage(String command) {
        return ("OFF".equals(command) ? "끄기" : "켜기") + "를 취소했어요.";
    }
}
