package com.example.homeassistantapp.alert;

import com.example.homeassistantapp.alert.AlertAction.Kind;
import com.example.homeassistantapp.alert.AlertState.DeviceRecord;
import com.example.homeassistantapp.alert.OfflineCheck.Reply;
import com.google.gson.Gson;

import org.junit.Test;

import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class OfflineCheckTest {
    private static final long MINUTE_MS = 60_000L;
    private static final long BASE = Instant.parse("2026-01-01T12:00:00Z").toEpochMilli();
    private static final Gson GSON = new Gson();
    private static final String EMPTY_DEVICES_JSON = "{\"totalCount\":0,\"devices\":[]}";

    private static final String UNAUTHORIZED_JSON =
            "{\"error\":{\"code\":\"UNAUTHORIZED\",\"message\":\"Unauthorized\"}}";

    @Test
    public void unverifiedNetwork_probesWithoutTokenThenCallsWithToken() {
        AlertState state = new AlertState();
        FakeServer server = FakeServer.of(unauthorizedReply(), new Reply(200, EMPTY_DEVICES_JSON));

        List<AlertAction> actions = OfflineCheck.run(server, state, "net-1", BASE);

        assertTrue(actions.isEmpty());
        assertEquals(Arrays.asList(false, true), server.calls);
        assertEquals("net-1", state.verifiedNetwork);
    }

    @Test
    public void verifiedNetwork_skipsProbeAndCallsOnlyWithToken() {
        AlertState state = new AlertState();
        state.verifiedNetwork = "net-1";
        FakeServer server = FakeServer.of(unauthorizedReply(), new Reply(200, EMPTY_DEVICES_JSON));

        List<AlertAction> actions = OfflineCheck.run(server, state, "net-1", BASE);

        assertTrue(actions.isEmpty());
        assertEquals(Collections.singletonList(true), server.calls);
    }

    @Test
    public void networkChanged_probesWithoutTokenAgain() {
        AlertState state = new AlertState();
        state.verifiedNetwork = "net-1";
        FakeServer server = FakeServer.of(unauthorizedReply(), new Reply(200, EMPTY_DEVICES_JSON));

        OfflineCheck.run(server, state, "net-2", BASE);

        assertEquals(Arrays.asList(false, true), server.calls);
        assertEquals("net-2", state.verifiedNetwork);
    }

    @Test
    public void nullNetworkKey_probesWithoutTokenEveryTime() {
        AlertState state = new AlertState();
        state.verifiedNetwork = "net-1";
        FakeServer server = FakeServer.of(unauthorizedReply(), new Reply(200, EMPTY_DEVICES_JSON));

        OfflineCheck.run(server, state, null, BASE);
        OfflineCheck.run(server, state, null, BASE + 15 * MINUTE_MS);

        assertEquals(Arrays.asList(false, true, false, true), server.calls);
        assertNull(state.verifiedNetwork);
    }

    @Test
    public void probeReturnsNonServerReply_doesNotSendTokenAndLeavesStateUnchanged() {
        String differentCodeBody = UNAUTHORIZED_JSON.replace("UNAUTHORIZED", "FORBIDDEN");
        Reply[] foreignReplies = {
                new Reply(200, EMPTY_DEVICES_JSON),
                new Reply(404, "Not Found"),
                new Reply(401, "<html>401 Unauthorized</html>"),
                new Reply(401, "{}"),
                new Reply(401, differentCodeBody)
        };

        for (Reply reply : foreignReplies) {
            AlertState state = populatedState("net-old");
            String before = GSON.toJson(state);
            FakeServer server = FakeServer.of(reply, new Reply(200, EMPTY_DEVICES_JSON));

            List<AlertAction> actions = OfflineCheck.run(server, state, "net-new", BASE);

            assertTrue(actions.isEmpty());
            assertEquals(Collections.singletonList(false), server.calls);
            assertEquals(before, GSON.toJson(state));
        }
    }

    @Test
    public void ioExceptionInProbeAndTokenStages_bothCountAsServerFailure() {
        AlertState state = new AlertState();

        // 1단계(토큰 없는 요청) IOException -> 1회 실패
        FakeServer failOnProbe = new FakeServer(
                () -> { throw new IOException("probe timeout"); },
                () -> new Reply(200, EMPTY_DEVICES_JSON));
        assertTrue(OfflineCheck.run(failOnProbe, state, "net-1", BASE).isEmpty());
        assertEquals(Collections.singletonList(false), failOnProbe.calls);
        assertEquals(1, state.serverFailures);
        assertNull(state.verifiedNetwork);

        // 2단계(토큰 요청) IOException -> 10분 뒤 2회째 실패로 서버 알림
        FakeServer failOnToken = new FakeServer(
                OfflineCheckTest::unauthorizedReply,
                () -> { throw new IOException("token timeout"); });
        List<AlertAction> actions = OfflineCheck.run(failOnToken, state, "net-1", BASE + 10 * MINUTE_MS);

        assertEquals(Arrays.asList(false, true), failOnToken.calls);
        assertEquals(1, actions.size());
        assertEquals(Kind.NOTIFY_SERVER, actions.get(0).kind);
        assertTrue(state.serverNotified);
    }

    @Test
    public void tokenRequest401_clearsServerFailureAndKeepsDeviceRecords() {
        AlertState state = populatedState("net-1");
        state.serverFailures = 2;
        state.lastServerFailureAt = BASE - 10 * MINUTE_MS;
        state.serverNotified = true;
        String devicesBefore = GSON.toJson(state.devices);

        FakeServer server = FakeServer.of(unauthorizedReply(), unauthorizedReply());
        List<AlertAction> actions = OfflineCheck.run(server, state, "net-1", BASE);

        assertEquals(Collections.singletonList(true), server.calls);
        assertEquals(1, actions.size());
        assertEquals(Kind.CLEAR_SERVER, actions.get(0).kind);
        assertEquals(0, state.serverFailures);
        assertNull(state.lastServerFailureAt);
        assertFalse(state.serverNotified);
        assertEquals(devicesBefore, GSON.toJson(state.devices));
    }

    @Test
    public void tokenRequest500MalformedJsonOrMissingDevices_leavesStateUnchanged() {
        Reply[] badReplies = {
                new Reply(500, "{\"error\":\"internal\"}"),
                new Reply(200, "{broken json"),
                new Reply(200, "{\"totalCount\":0}")
        };

        for (Reply reply : badReplies) {
            AlertState state = populatedState("net-1");
            String before = GSON.toJson(state);
            FakeServer server = FakeServer.of(unauthorizedReply(), reply);

            List<AlertAction> actions = OfflineCheck.run(server, state, "net-1", BASE);

            assertTrue(actions.isEmpty());
            assertEquals(Collections.singletonList(true), server.calls);
            assertEquals(before, GSON.toJson(state));
        }
    }

    @Test
    public void tokenRequest200_clearsServerAlertAndJudgesDevices() {
        AlertState state = new AlertState();
        state.verifiedNetwork = "net-1";
        state.serverFailures = 2;
        state.lastServerFailureAt = BASE - 10 * MINUTE_MS;
        state.serverNotified = true;

        String body = offlineDeviceJson("d1", "거실 스위치", BASE - 30 * MINUTE_MS - 1);
        FakeServer server = FakeServer.of(unauthorizedReply(), new Reply(200, body));

        List<AlertAction> actions = OfflineCheck.run(server, state, "net-1", BASE);

        assertEquals(2, actions.size());
        assertEquals(Kind.CLEAR_SERVER, actions.get(0).kind);
        assertEquals(Kind.NOTIFY_DEVICE, actions.get(1).kind);
        assertEquals("d1", actions.get(1).deviceId);
        assertEquals("거실 스위치", actions.get(1).deviceName);
        assertFalse(state.serverNotified);
        assertEquals(0, state.serverFailures);
        assertTrue(state.devices.get("d1").notified);
    }

    @Test
    public void statePersistedWithGson_continuesSameJudgments() {
        AlertState state = new AlertState();
        long outageStart = BASE - 20 * MINUTE_MS;
        FakeServer firstServer = FakeServer.of(
                unauthorizedReply(),
                new Reply(200, offlineDeviceJson("d1", "거실 스위치", outageStart)));

        assertTrue(OfflineCheck.run(firstServer, state, "net-1", BASE).isEmpty());
        assertEquals(Arrays.asList(false, true), firstServer.calls);

        // Gson으로 저장했다가 다시 읽은 상태로 다음 확인을 이어 간다. 시각이 오지 않아야 저장된 값이 쓰인다.
        AlertState restored = GSON.fromJson(GSON.toJson(state), AlertState.class);
        FakeServer secondServer = FakeServer.of(
                unauthorizedReply(),
                new Reply(200, offlineDeviceJson("d1", "거실 스위치", outageStart).replace("offlineSince", "ignored")));

        List<AlertAction> actions = OfflineCheck.run(secondServer, restored, "net-1", BASE + 11 * MINUTE_MS);

        assertEquals(Collections.singletonList(true), secondServer.calls);
        assertEquals(1, actions.size());
        assertEquals(Kind.NOTIFY_DEVICE, actions.get(0).kind);
        assertEquals("d1", actions.get(0).deviceId);
        assertEquals(Long.valueOf(outageStart), restored.devices.get("d1").since);
    }

    private static AlertState populatedState(String verifiedNetwork) {
        AlertState state = new AlertState();
        state.verifiedNetwork = verifiedNetwork;
        state.serverFailures = 1;
        state.lastServerFailureAt = BASE - 15 * MINUTE_MS;
        DeviceRecord record = new DeviceRecord();
        record.since = BASE - 20 * MINUTE_MS;
        state.devices.put("d1", record);
        return state;
    }

    private static String offlineDeviceJson(String id, String name, long offlineSinceMs) {
        return "{\"totalCount\":1,\"devices\":[{\"deviceId\":\"" + id
                + "\",\"name\":\"" + name
                + "\",\"state\":\"OFFLINE\",\"offlineSince\":\""
                + Instant.ofEpochMilli(offlineSinceMs) + "\"}]}";
    }

    private static Reply unauthorizedReply() {
        return new Reply(401, UNAUTHORIZED_JSON);
    }

    @FunctionalInterface
    private interface ReplySupplier {
        Reply get() throws IOException;
    }

    private static final class FakeServer implements OfflineCheck.Server {
        final List<Boolean> calls = new ArrayList<>();
        private final ReplySupplier probeReply;
        private final ReplySupplier tokenReply;

        FakeServer(ReplySupplier probeReply, ReplySupplier tokenReply) {
            this.probeReply = probeReply;
            this.tokenReply = tokenReply;
        }

        static FakeServer of(Reply probeReply, Reply tokenReply) {
            return new FakeServer(() -> probeReply, () -> tokenReply);
        }

        @Override
        public Reply list(boolean withToken) throws IOException {
            calls.add(withToken);
            return (withToken ? tokenReply : probeReply).get();
        }
    }
}
