package com.example.homeassistantapp.viewmodel;

import com.example.homeassistantapp.dto.ControlRequest;

import java.util.function.Consumer;

/** 강제 끄기 확인을 한 번에 하나만 기다린다. 사용자가 확인해야만 강제 요청이 만들어진다. */
final class ForceOffConfirmation {
    private ForceOffPrompt waiting;

    /** 확인을 받아야 하면 기다리기 시작하고 true. false면 보통 실패로 처리한다. */
    boolean ask(ControlOutcome outcome, ControlRequest request, String deviceName) {
        if (outcome != ControlOutcome.PC_AGENT_UNAVAILABLE) return false;
        if (!"OFF".equals(request.command)) return false;
        // 강제 요청까지 거절됐을 때 다시 물으면 확인 창이 끝없이 반복된다.
        if (Boolean.TRUE.equals(request.force)) return false;
        if (waiting != null && !waiting.deviceId.equals(request.deviceId)) return false;

        waiting = new ForceOffPrompt(request.deviceId, deviceName);
        return true;
    }

    /** 기다리는 확인이 없으면 null. */
    ForceOffPrompt waiting() {
        return waiting;
    }

    void cancel() {
        waiting = null;
    }

    void confirm(String deviceId, Consumer<ControlRequest> sender) {
        if (waiting == null || !waiting.deviceId.equals(deviceId)) return;
        // 먼저 지워야 버튼을 빠르게 두 번 눌러도 한 번만 보낸다.
        waiting = null;
        sender.accept(ControlRequest.forceOff(deviceId));
    }
}
