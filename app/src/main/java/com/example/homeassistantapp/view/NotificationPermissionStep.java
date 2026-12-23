package com.example.homeassistantapp.view;

/** 오프라인 알림을 켤 때 알림 권한 상태에 따라 할 일을 정한다. */
public enum NotificationPermissionStep {
    /** 알림을 띄울 수 있음: 바로 켠다 */
    TURN_ON,
    /** 시스템 권한 창을 띄운다 */
    ASK,
    /** 시스템 창으로는 풀 수 없음: 알림 설정 화면으로 보낸다 */
    OPEN_SETTINGS;

    /**
     * needsRuntimePermission은 Android 13 이상에서 권한을 아직 받지 못했을 때 true.
     * 물어본 적이 있는데 설명 표시(rationale)가 false면 시스템 창이 다시 뜨지 않는 상태로 본다.
     */
    public static NotificationPermissionStep next(boolean canNotify, boolean needsRuntimePermission,
                                                  boolean askedBefore, boolean showRationale) {
        if (canNotify) return TURN_ON;
        boolean canAsk = !askedBefore || showRationale;
        return needsRuntimePermission && canAsk ? ASK : OPEN_SETTINGS;
    }
}
