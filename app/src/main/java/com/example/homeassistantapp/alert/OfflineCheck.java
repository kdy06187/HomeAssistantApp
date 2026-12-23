package com.example.homeassistantapp.alert;

import com.example.homeassistantapp.dto.Device;
import com.example.homeassistantapp.dto.DeviceListResponse;
import com.example.homeassistantapp.network.ApiError;
import com.google.gson.Gson;
import com.google.gson.JsonParseException;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** 서버에 한 번 물어보고, 답에 맞는 판단 규칙을 부른다. */
public final class OfflineCheck {
    /** 기기 목록 요청. 통신에 실패하면 IOException. */
    public interface Server {
        Reply list(boolean withToken) throws IOException;
    }

    public static final class Reply {
        public final int httpCode;
        public final String body;

        public Reply(int httpCode, String body) {
            this.httpCode = httpCode;
            this.body = body;
        }
    }

    private OfflineCheck() {}

    /** networkKey는 지금 연결된 네트워크를 가리키는 값. 모르면 null이고, 그때는 매번 서버부터 확인한다. */
    public static List<AlertAction> run(Server server, AlertState state, String networkKey, long nowMs) {
        try {
            boolean verified = networkKey != null && networkKey.equals(state.verifiedNetwork);
            if (!verified) {
                // 다른 집에서 같은 주소를 쓰는 기기에 토큰을 보내지 않도록, 토큰 없이 먼저 물어본다.
                if (!isOurServer(server.list(false))) return Collections.emptyList();
                state.verifiedNetwork = networkKey;
            }
            return judge(server.list(true), state, nowMs);
        } catch (IOException e) {
            return OfflineAlertRules.onServerFailure(state, nowMs);
        }
    }

    private static boolean isOurServer(Reply reply) {
        return reply.httpCode == 401 && ApiError.parse(reply.httpCode, reply.body).is("UNAUTHORIZED");
    }

    private static List<AlertAction> judge(Reply reply, AlertState state, long nowMs) {
        if (reply.httpCode == 401) return OfflineAlertRules.onServerReached(state);
        if (reply.httpCode < 200 || reply.httpCode > 299) return Collections.emptyList();
        List<Device> devices = parseDevices(reply.body);
        if (devices == null) return Collections.emptyList();

        List<AlertAction> actions = new ArrayList<>(OfflineAlertRules.onServerReached(state));
        actions.addAll(OfflineAlertRules.onDevices(state, devices, nowMs));
        return actions;
    }

    /** 기기 목록으로 읽을 수 없으면 null. */
    private static List<Device> parseDevices(String body) {
        if (body == null) return null;
        try {
            DeviceListResponse response = new Gson().fromJson(body, DeviceListResponse.class);
            return response != null ? response.devices : null;
        } catch (JsonParseException e) {
            return null;
        }
    }
}
