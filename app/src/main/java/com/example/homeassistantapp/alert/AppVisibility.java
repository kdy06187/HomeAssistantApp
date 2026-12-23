package com.example.homeassistantapp.alert;

/** 앱이 화면에 떠 있는지. 메인 스레드가 바꾸고 확인 작업 스레드가 읽으므로 volatile. */
public final class AppVisibility {
    private static volatile boolean visible;

    private AppVisibility() {}

    public static void setVisible(boolean nowVisible) {
        visible = nowVisible;
    }

    public static boolean isVisible() {
        return visible;
    }
}
