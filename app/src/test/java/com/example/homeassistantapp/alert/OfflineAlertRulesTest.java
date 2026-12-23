package com.example.homeassistantapp.alert;

import com.example.homeassistantapp.alert.AlertAction.Kind;
import com.example.homeassistantapp.alert.AlertState.DeviceRecord;
import com.example.homeassistantapp.dto.Device;

import org.junit.Test;

import java.time.Instant;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class OfflineAlertRulesTest {
    private static final long SECOND_MS = 1_000L;
    private static final long MINUTE_MS = 60_000L;
    private static final long OFFLINE_LIMIT_MS = 30 * MINUTE_MS;
    private static final long RECOVERY_GAP_MS = 10 * MINUTE_MS;
    private static final long FAILURE_MIN_GAP_MS = 10 * MINUTE_MS;
    private static final long FAILURE_MAX_GAP_MS = 120 * MINUTE_MS;
    private static final long BASE = Instant.parse("2026-01-01T12:00:00Z").toEpochMilli();

    @Test
    public void offlineBoundary_doesNotNotifyAtExactly30MinutesAndNotifiesAfter1Ms() {
        AlertState state = new AlertState();
        Device device = offlineDevice("d1", "거실 스위치", iso(BASE));

        List<AlertAction> atLimit = OfflineAlertRules.onDevices(
                state, Collections.singletonList(device), BASE + OFFLINE_LIMIT_MS);
        assertTrue(atLimit.isEmpty());
        assertFalse(state.devices.get("d1").notified);

        List<AlertAction> afterLimit = OfflineAlertRules.onDevices(
                state, Collections.singletonList(device), BASE + OFFLINE_LIMIT_MS + 1);
        assertSingleDeviceAction(afterLimit, Kind.NOTIFY_DEVICE, "d1", "거실 스위치");
        assertTrue(state.devices.get("d1").notified);
    }

    @Test
    public void continuedOffline_doesNotNotifyAgain() {
        AlertState state = new AlertState();
        Device device = offlineDevice("d1", "거실 스위치", iso(BASE));

        List<AlertAction> first = OfflineAlertRules.onDevices(
                state, Collections.singletonList(device), BASE + OFFLINE_LIMIT_MS + 1);
        assertSingleDeviceAction(first, Kind.NOTIFY_DEVICE, "d1", "거실 스위치");

        assertTrue(OfflineAlertRules.onDevices(
                state, Collections.singletonList(device), BASE + 45 * MINUTE_MS).isEmpty());
        assertTrue(OfflineAlertRules.onDevices(
                state, Collections.singletonList(device), BASE + 90 * MINUTE_MS).isEmpty());
    }

    @Test
    public void returnsOnlineWithin30Minutes_doesNotNotifyAndRemovesRecord() {
        AlertState state = new AlertState();
        Device offline = offlineDevice("d1", "거실 스위치", iso(BASE));

        assertTrue(OfflineAlertRules.onDevices(
                state, Collections.singletonList(offline), BASE + 20 * MINUTE_MS).isEmpty());
        assertNotNull(state.devices.get("d1"));

        assertTrue(OfflineAlertRules.onDevices(
                state, Collections.singletonList(onlineDevice("d1", "ON")), BASE + 25 * MINUTE_MS).isEmpty());
        assertFalse(state.devices.containsKey("d1"));
    }

    @Test
    public void serverRestartMovesOfflineSinceLater_countsFromReportedTime() {
        AlertState state = new AlertState();
        assertTrue(OfflineAlertRules.onDevices(
                state,
                Collections.singletonList(offlineDevice("d1", "거실 스위치", iso(BASE))),
                BASE + 20 * MINUTE_MS).isEmpty());

        long restartedSince = BASE + 25 * MINUTE_MS;
        Device afterRestart = offlineDevice("d1", "거실 스위치", iso(restartedSince));
        assertTrue(OfflineAlertRules.onDevices(
                state, Collections.singletonList(afterRestart), restartedSince + OFFLINE_LIMIT_MS).isEmpty());
        assertEquals(Long.valueOf(restartedSince), state.devices.get("d1").since);

        assertSingleDeviceAction(
                OfflineAlertRules.onDevices(
                        state, Collections.singletonList(afterRestart), restartedSince + OFFLINE_LIMIT_MS + 1),
                Kind.NOTIFY_DEVICE, "d1", "거실 스위치");
    }

    @Test
    public void unseenRecoveryThenNewOutage_doesNotNotifyUntilNewOutageLasts30Minutes() {
        AlertState state = new AlertState();
        assertTrue(OfflineAlertRules.onDevices(
                state,
                Collections.singletonList(offlineDevice("d1", "거실 스위치", iso(BASE))),
                BASE + 15 * MINUTE_MS).isEmpty());

        // 절전으로 두 시간 동안 확인하지 못한 사이에 복구됐다가 3분 전에 다시 끊겼다.
        long newOutage = BASE + 123 * MINUTE_MS;
        Device offlineAgain = offlineDevice("d1", "거실 스위치", iso(newOutage));
        assertTrue(OfflineAlertRules.onDevices(
                state, Collections.singletonList(offlineAgain), newOutage + 3 * MINUTE_MS).isEmpty());

        assertSingleDeviceAction(
                OfflineAlertRules.onDevices(
                        state, Collections.singletonList(offlineAgain), newOutage + OFFLINE_LIMIT_MS + 1),
                Kind.NOTIFY_DEVICE, "d1", "거실 스위치");
    }

    @Test
    public void unusableOfflineSince_keepsRecordedSince() {
        long now = BASE + OFFLINE_LIMIT_MS + 1;
        for (String unusable : new String[]{null, "not-a-timestamp", iso(now + 1)}) {
            AlertState state = new AlertState();
            assertTrue(OfflineAlertRules.onDevices(
                    state,
                    Collections.singletonList(offlineDevice("d1", "거실 스위치", iso(BASE))),
                    BASE + 15 * MINUTE_MS).isEmpty());

            assertSingleDeviceAction(
                    OfflineAlertRules.onDevices(
                            state, Collections.singletonList(offlineDevice("d1", "거실 스위치", unusable)), now),
                    Kind.NOTIFY_DEVICE, "d1", "거실 스위치");
            assertEquals(Long.valueOf(BASE), state.devices.get("d1").since);
        }
    }

    @Test
    public void laterOfflineSinceAfterNotification_doesNotNotifyAgain() {
        AlertState state = new AlertState();
        long notifiedAt = BASE + OFFLINE_LIMIT_MS + 1;
        assertSingleDeviceAction(
                OfflineAlertRules.onDevices(
                        state,
                        Collections.singletonList(offlineDevice("d1", "거실 스위치", iso(BASE))),
                        notifiedAt),
                Kind.NOTIFY_DEVICE, "d1", "거실 스위치");

        assertTrue(OfflineAlertRules.onDevices(
                state,
                Collections.singletonList(offlineDevice("d1", "거실 스위치", iso(notifiedAt))),
                notifiedAt + 2 * OFFLINE_LIMIT_MS).isEmpty());
    }

    @Test
    public void briefOffAfterNotificationThenOfflineAgain_doesNotNotifyAgain() {
        AlertState state = new AlertState();
        long notifiedAt = BASE + OFFLINE_LIMIT_MS + 1;
        assertSingleDeviceAction(
                OfflineAlertRules.onDevices(
                        state,
                        Collections.singletonList(offlineDevice("d1", "거실 스위치", iso(BASE))),
                        notifiedAt),
                Kind.NOTIFY_DEVICE, "d1", "거실 스위치");

        assertTrue(OfflineAlertRules.onDevices(
                state, Collections.singletonList(onlineDevice("d1", "OFF")), notifiedAt + 5 * MINUTE_MS).isEmpty());
        assertTrue(state.devices.get("d1").notified);

        Device offlineAgain = offlineDevice("d1", "거실 스위치", iso(notifiedAt + 10 * MINUTE_MS));
        assertTrue(OfflineAlertRules.onDevices(
                state, Collections.singletonList(offlineAgain), notifiedAt + 50 * MINUTE_MS).isEmpty());
        assertNull(state.devices.get("d1").onlineAt);
    }

    @Test
    public void twoOnlineChecks10MinutesApart_clearsDeviceAndAllowsNextNotification() {
        AlertState state = new AlertState();
        long notifiedAt = BASE + OFFLINE_LIMIT_MS + 1;
        assertSingleDeviceAction(
                OfflineAlertRules.onDevices(
                        state,
                        Collections.singletonList(offlineDevice("d1", "거실 스위치", iso(BASE))),
                        notifiedAt),
                Kind.NOTIFY_DEVICE, "d1", "거실 스위치");

        long firstOnline = notifiedAt + 15 * MINUTE_MS;
        assertTrue(OfflineAlertRules.onDevices(
                state, Collections.singletonList(onlineDevice("d1", "ON")), firstOnline).isEmpty());
        assertEquals(Long.valueOf(firstOnline), state.devices.get("d1").onlineAt);

        // 9분 59초는 복구로 보지 않는다.
        assertTrue(OfflineAlertRules.onDevices(
                state,
                Collections.singletonList(onlineDevice("d1", "OFF")),
                firstOnline + 9 * MINUTE_MS + 59 * SECOND_MS).isEmpty());
        assertTrue(state.devices.containsKey("d1"));

        List<AlertAction> cleared = OfflineAlertRules.onDevices(
                state, Collections.singletonList(onlineDevice("d1", "ON")), firstOnline + RECOVERY_GAP_MS);
        assertSingleDeviceAction(cleared, Kind.CLEAR_DEVICE, "d1", null);
        assertFalse(state.devices.containsKey("d1"));

        long newOutageStart = firstOnline + 20 * MINUTE_MS;
        List<AlertAction> reNotified = OfflineAlertRules.onDevices(
                state,
                Collections.singletonList(offlineDevice("d1", "거실 스위치", iso(newOutageStart))),
                newOutageStart + OFFLINE_LIMIT_MS + 1);
        assertSingleDeviceAction(reNotified, Kind.NOTIFY_DEVICE, "d1", "거실 스위치");
    }

    @Test
    public void unknownState_leavesDeviceRecordUntouched() {
        AlertState state = new AlertState();
        DeviceRecord unnotified = new DeviceRecord();
        unnotified.since = BASE;
        unnotified.notified = false;
        state.devices.put("d1", unnotified);

        DeviceRecord notified = new DeviceRecord();
        notified.notified = true;
        notified.onlineAt = BASE + 5 * MINUTE_MS;
        state.devices.put("d2", notified);

        List<AlertAction> actions = OfflineAlertRules.onDevices(
                state,
                Arrays.asList(deviceWithState("d1", "UNKNOWN"), deviceWithState("d2", "UNKNOWN")),
                BASE + 60 * MINUTE_MS);

        assertTrue(actions.isEmpty());
        assertEquals(Long.valueOf(BASE), state.devices.get("d1").since);
        assertFalse(state.devices.get("d1").notified);
        assertNull(state.devices.get("d1").onlineAt);
        assertNull(state.devices.get("d2").since);
        assertTrue(state.devices.get("d2").notified);
        assertEquals(Long.valueOf(BASE + 5 * MINUTE_MS), state.devices.get("d2").onlineAt);
    }

    @Test
    public void unlistedDevices_removedAndClearEmittedOnlyWhenNotified() {
        AlertState state = new AlertState();
        DeviceRecord notified = new DeviceRecord();
        notified.since = BASE;
        notified.notified = true;
        state.devices.put("d-notified", notified);

        DeviceRecord pending = new DeviceRecord();
        pending.since = BASE;
        pending.notified = false;
        state.devices.put("d-pending", pending);

        List<AlertAction> actions = OfflineAlertRules.onDevices(
                state, Collections.emptyList(), BASE + 15 * MINUTE_MS);

        assertSingleDeviceAction(actions, Kind.CLEAR_DEVICE, "d-notified", null);
        assertTrue(state.devices.isEmpty());
    }

    @Test
    public void nullMalformedOrFutureOfflineSince_countsFromNow() {
        assertCountsFromNow("d-null", null);
        assertCountsFromNow("d-bad", "not-a-timestamp");
        assertCountsFromNow("d-future", iso(BASE + 60 * MINUTE_MS));
    }

    @Test
    public void twoDevices_doNotInterfereWithEachOther() {
        AlertState state = new AlertState();
        Device devA = offlineDevice("dA", "거실 스위치", iso(BASE));
        Device devB = offlineDevice("dB", "안방 플러그", iso(BASE + 20 * MINUTE_MS));

        List<AlertAction> first = OfflineAlertRules.onDevices(
                state, Arrays.asList(devA, devB), BASE + OFFLINE_LIMIT_MS + 1);
        assertSingleDeviceAction(first, Kind.NOTIFY_DEVICE, "dA", "거실 스위치");
        assertTrue(state.devices.get("dA").notified);
        assertFalse(state.devices.get("dB").notified);

        List<AlertAction> second = OfflineAlertRules.onDevices(
                state,
                Arrays.asList(devA, onlineDevice("dB", "ON")),
                BASE + 35 * MINUTE_MS);
        assertTrue(second.isEmpty());
        assertTrue(state.devices.get("dA").notified);
        assertFalse(state.devices.containsKey("dB"));
    }

    @Test
    public void deviceWithNullId_isSkipped() {
        AlertState state = new AlertState();
        Device nullId = offlineDevice(null, "이름", iso(BASE));
        Device valid = offlineDevice("d1", "거실 스위치", iso(BASE));

        List<AlertAction> actions = OfflineAlertRules.onDevices(
                state, Arrays.asList(nullId, valid), BASE + OFFLINE_LIMIT_MS + 1);

        assertSingleDeviceAction(actions, Kind.NOTIFY_DEVICE, "d1", "거실 스위치");
        assertEquals(1, state.devices.size());
        assertTrue(state.devices.containsKey("d1"));
    }

    @Test
    public void serverFailures_notifiesOnceOnSecondFailureAfter10MinutesAndNotOnThird() {
        AlertState state = new AlertState();

        assertTrue(OfflineAlertRules.onServerFailure(state, BASE).isEmpty());
        assertEquals(1, state.serverFailures);
        assertFalse(state.serverNotified);

        List<AlertAction> second = OfflineAlertRules.onServerFailure(state, BASE + FAILURE_MIN_GAP_MS);
        assertSingleServerAction(second, Kind.NOTIFY_SERVER);
        assertTrue(state.serverNotified);

        assertTrue(OfflineAlertRules.onServerFailure(state, BASE + 2 * FAILURE_MIN_GAP_MS).isEmpty());
        assertTrue(state.serverNotified);
    }

    @Test
    public void serverFailureUnder10Minutes_isIgnoredAndKeepsFirstFailureTimestamp() {
        AlertState state = new AlertState();
        assertTrue(OfflineAlertRules.onServerFailure(state, BASE).isEmpty());

        assertTrue(OfflineAlertRules.onServerFailure(state, BASE + FAILURE_MIN_GAP_MS - 1).isEmpty());
        assertEquals(1, state.serverFailures);
        assertEquals(Long.valueOf(BASE), state.lastServerFailureAt);
        assertFalse(state.serverNotified);

        // 첫 실패 시각이 유지되었으므로 BASE + 10분 시점에 2회째로 인정된다.
        List<AlertAction> second = OfflineAlertRules.onServerFailure(state, BASE + FAILURE_MIN_GAP_MS);
        assertSingleServerAction(second, Kind.NOTIFY_SERVER);
    }

    @Test
    public void serverFailureAtExactly2Hours_isConsecutive() {
        AlertState state = new AlertState();
        assertTrue(OfflineAlertRules.onServerFailure(state, BASE).isEmpty());

        List<AlertAction> second = OfflineAlertRules.onServerFailure(state, BASE + FAILURE_MAX_GAP_MS);
        assertSingleServerAction(second, Kind.NOTIFY_SERVER);
    }

    @Test
    public void serverFailureOver2Hours_restartsCountFromOne() {
        AlertState state = new AlertState();
        assertTrue(OfflineAlertRules.onServerFailure(state, BASE).isEmpty());

        long afterLimit = BASE + FAILURE_MAX_GAP_MS + 1;
        assertTrue(OfflineAlertRules.onServerFailure(state, afterLimit).isEmpty());
        assertEquals(1, state.serverFailures);
        assertEquals(Long.valueOf(afterLimit), state.lastServerFailureAt);
        assertFalse(state.serverNotified);

        List<AlertAction> next = OfflineAlertRules.onServerFailure(state, afterLimit + FAILURE_MIN_GAP_MS);
        assertSingleServerAction(next, Kind.NOTIFY_SERVER);
    }

    @Test
    public void serverFailureWhenClockMovesBackward_restartsCountFromOne() {
        AlertState state = new AlertState();
        assertTrue(OfflineAlertRules.onServerFailure(state, BASE).isEmpty());

        long earlier = BASE - 5 * MINUTE_MS;
        assertTrue(OfflineAlertRules.onServerFailure(state, earlier).isEmpty());
        assertEquals(1, state.serverFailures);
        assertEquals(Long.valueOf(earlier), state.lastServerFailureAt);
        assertFalse(state.serverNotified);

        List<AlertAction> next = OfflineAlertRules.onServerFailure(state, earlier + FAILURE_MIN_GAP_MS);
        assertSingleServerAction(next, Kind.NOTIFY_SERVER);
    }

    @Test
    public void serverReached_clearsNotificationAndResetsSoFutureFailuresCanNotifyAgain() {
        AlertState state = new AlertState();
        OfflineAlertRules.onServerFailure(state, BASE);
        assertSingleServerAction(
                OfflineAlertRules.onServerFailure(state, BASE + FAILURE_MIN_GAP_MS),
                Kind.NOTIFY_SERVER);

        List<AlertAction> cleared = OfflineAlertRules.onServerReached(state);
        assertSingleServerAction(cleared, Kind.CLEAR_SERVER);
        assertEquals(0, state.serverFailures);
        assertNull(state.lastServerFailureAt);
        assertFalse(state.serverNotified);

        long later = BASE + 30 * MINUTE_MS;
        assertTrue(OfflineAlertRules.onServerFailure(state, later).isEmpty());
        assertSingleServerAction(
                OfflineAlertRules.onServerFailure(state, later + FAILURE_MIN_GAP_MS),
                Kind.NOTIFY_SERVER);
    }

    private static void assertCountsFromNow(String id, String offlineSince) {
        AlertState state = new AlertState();
        Device device = offlineDevice(id, "거실 스위치", offlineSince);

        assertTrue(OfflineAlertRules.onDevices(state, Collections.singletonList(device), BASE).isEmpty());
        assertEquals(Long.valueOf(BASE), state.devices.get(id).since);

        assertTrue(OfflineAlertRules.onDevices(
                state, Collections.singletonList(device), BASE + OFFLINE_LIMIT_MS).isEmpty());

        List<AlertAction> actions = OfflineAlertRules.onDevices(
                state, Collections.singletonList(device), BASE + OFFLINE_LIMIT_MS + 1);
        assertSingleDeviceAction(actions, Kind.NOTIFY_DEVICE, id, "거실 스위치");
    }

    private static Device offlineDevice(String id, String name, String offlineSince) {
        Device device = new Device();
        device.id = id;
        device.name = name;
        device.state = "OFFLINE";
        device.offlineSince = offlineSince;
        return device;
    }

    private static Device onlineDevice(String id, String state) {
        return deviceWithState(id, state);
    }

    private static Device deviceWithState(String id, String state) {
        Device device = new Device();
        device.id = id;
        device.name = "거실 스위치";
        device.state = state;
        return device;
    }

    private static String iso(long epochMs) {
        return Instant.ofEpochMilli(epochMs).toString();
    }

    private static void assertSingleDeviceAction(
            List<AlertAction> actions, Kind kind, String deviceId, String deviceName) {
        assertEquals(1, actions.size());
        AlertAction action = actions.get(0);
        assertEquals(kind, action.kind);
        assertEquals(deviceId, action.deviceId);
        assertEquals(deviceName, action.deviceName);
    }

    private static void assertSingleServerAction(List<AlertAction> actions, Kind kind) {
        assertEquals(1, actions.size());
        AlertAction action = actions.get(0);
        assertEquals(kind, action.kind);
        assertNull(action.deviceId);
        assertNull(action.deviceName);
    }
}
