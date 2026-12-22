package com.example.homeassistantapp.view;

/** 오프라인 알림 스위치 아래에 보일 안내. 한 번에 하나만 보인다. */
public enum AlertGuide {
    NONE,
    /** 알림이 막혀 있어 확인도 하지 않는다 */
    PERMISSION,
    /** 절전이 앱을 멈춰 확인이 늦거나 빠질 수 있다 */
    BATTERY;

    /** 알림이 막혀 있으면 배터리를 풀어도 소용이 없어 권한부터 안내한다. */
    public static AlertGuide of(boolean enabled, boolean canNotify, boolean batteryUnrestricted) {
        if (!enabled) return NONE;
        if (!canNotify) return PERMISSION;
        return batteryUnrestricted ? NONE : BATTERY;
    }
}
