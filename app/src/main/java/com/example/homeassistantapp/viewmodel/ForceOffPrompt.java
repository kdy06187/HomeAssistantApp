package com.example.homeassistantapp.viewmodel;

/** 강제로 끌지 묻는 확인 한 건. */
public final class ForceOffPrompt {
    public final String deviceId;
    public final String deviceName;

    ForceOffPrompt(String deviceId, String deviceName) {
        this.deviceId = deviceId;
        this.deviceName = deviceName;
    }

    public String message() {
        boolean hasName = deviceName != null && !deviceName.isEmpty();
        String subject = hasName
                ? "‘" + deviceName + "’" + ControlFailure.subjectParticle(deviceName)
                : "PC가";
        return subject + " 종료 신호를 받지 못해서 전원을 그대로 뒀어요. "
                + "강제로 끄면 저장하지 않은 작업을 잃을 수 있어요.";
    }
}
