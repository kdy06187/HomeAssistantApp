package com.example.homeassistantapp.alert;

/** 판단 결과로 할 일 하나. 알림 문구도 여기서 만든다. */
public final class AlertAction {
    public enum Kind { NOTIFY_DEVICE, CLEAR_DEVICE, NOTIFY_SERVER, CLEAR_SERVER }

    public final Kind kind;
    /** 서버에 대한 일이면 null */
    public final String deviceId;
    /** 이름을 모르면 null */
    public final String deviceName;

    private AlertAction(Kind kind, String deviceId, String deviceName) {
        this.kind = kind;
        this.deviceId = deviceId;
        this.deviceName = deviceName;
    }

    public static AlertAction notifyDevice(String deviceId, String deviceName) {
        return new AlertAction(Kind.NOTIFY_DEVICE, deviceId, deviceName);
    }

    public static AlertAction clearDevice(String deviceId) {
        return new AlertAction(Kind.CLEAR_DEVICE, deviceId, null);
    }

    public static AlertAction notifyServer() {
        return new AlertAction(Kind.NOTIFY_SERVER, null, null);
    }

    public static AlertAction clearServer() {
        return new AlertAction(Kind.CLEAR_SERVER, null, null);
    }

    /** 알림 제목. 지우는 일이면 null. */
    public String title() {
        switch (kind) {
            case NOTIFY_DEVICE:
                return hasName() ? "‘" + deviceName + "’가 오프라인이에요" : "기기가 오프라인이에요";
            case NOTIFY_SERVER:
                return "홈 서버에 연결할 수 없어요";
            default:
                return null;
        }
    }

    /** 알림 본문. 지우는 일이면 null. */
    public String text() {
        switch (kind) {
            case NOTIFY_DEVICE:
                return "30분 넘게 응답이 없어요. 전원과 Wi-Fi를 확인해 주세요.";
            case NOTIFY_SERVER:
                return "서버가 켜져 있는지 확인해 주세요. 다른 곳의 Wi-Fi라면 무시해도 돼요.";
            default:
                return null;
        }
    }

    private boolean hasName() {
        return deviceName != null && !deviceName.trim().isEmpty();
    }
}
