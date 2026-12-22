package com.example.homeassistantapp.alert;

import java.util.HashMap;
import java.util.Map;

/** 확인 사이에 기억해 두는 값. Gson으로 저장한다. 시각은 모두 epoch ms이고, 없으면 null. */
public class AlertState {
    public Map<String, DeviceRecord> devices = new HashMap<>();
    public int serverFailures;
    public Long lastServerFailureAt;
    public boolean serverNotified;
    /** 이 서버가 맞는지 확인을 마친 네트워크 */
    public String verifiedNetwork;

    public static class DeviceRecord {
        /** 오프라인이 시작된 시각 */
        public Long since;
        public boolean notified;
        /** 알린 뒤 다시 켜진 것을 처음 본 시각 */
        public Long onlineAt;
    }
}
