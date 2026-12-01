package com.example.homeassistantapp.viewmodel;

/** 화면 아래 Snackbar로 보일 안내 한 건. 읽을 내용이 있으면(important) 더 오래 두고 "확인"으로 닫게 한다. */
public final class Notice {
    public static final int IMPORTANT_DURATION_MS = 8000;
    public static final String IMPORTANT_ACTION = "확인";

    public final String message;
    public final boolean important;

    private Notice(String message, boolean important) {
        this.message = message;
        this.important = important;
    }

    /** 짧은 확인·실패 알림(기본 길이). */
    public static Notice brief(String message) {
        return new Notice(message, false);
    }

    /** 복구 날짜·예약 시간처럼 읽고 기억해야 하는 안내. */
    public static Notice important(String message) {
        return new Notice(message, true);
    }

    /** 닫기 버튼 문구. 짧은 알림은 버튼 없이 저절로 사라진다. */
    public String actionLabel() {
        return important ? IMPORTANT_ACTION : null;
    }
}
