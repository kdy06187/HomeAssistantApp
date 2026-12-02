package com.example.homeassistantapp.view;

import com.example.homeassistantapp.network.ConnectionState;

/** "목록을 불러오지 못했어요" 화면의 설명과 버튼. 위 배너와 같은 원인을 말하도록 연결 상태로 고른다. */
public final class ListFailureText {
    public enum Action { RETRY, OPEN_SETTINGS }

    public final String body;
    public final String buttonLabel;
    public final Action action;

    private ListFailureText(String body, String buttonLabel, Action action) {
        this.body = body;
        this.buttonLabel = buttonLabel;
        this.action = action;
    }

    public static ListFailureText of(ConnectionState.Kind kind) {
        if (kind == ConnectionState.Kind.TOKEN_ERROR) {
            return new ListFailureText("API 토큰이 맞지 않아요. 설정에서 토큰을 확인해 주세요.",
                    "설정으로", Action.OPEN_SETTINGS);
        }
        return new ListFailureText("서버가 켜져 있는지, 같은 Wi-Fi인지 확인한 뒤 다시 시도해 주세요.",
                "다시 시도", Action.RETRY);
    }
}
