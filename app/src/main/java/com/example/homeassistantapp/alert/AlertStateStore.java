package com.example.homeassistantapp.alert;

import android.content.Context;
import android.content.SharedPreferences;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;

import java.util.HashMap;

/**
 * 알림 스위치와 확인 상태 보관. 확인 작업과 설정 화면이 서로 다른 스레드에서 쓰므로 모두 클래스 단위로 잠근다.
 * revision은 상태를 지울 때마다 오른다. 확인 도중에 지워졌으면 옛 상태를 저장하지 않는 데 쓴다.
 */
public final class AlertStateStore {
    private static final String PREFS_NAME = "AlertPrefs";
    private static final String KEY_ENABLED = "ENABLED";
    private static final String KEY_PERMISSION_ASKED = "PERMISSION_ASKED";
    private static final String KEY_STATE = "STATE";
    private static final String KEY_REVISION = "REVISION";

    private AlertStateStore() {}

    public static synchronized boolean isEnabled(Context context) {
        return prefs(context).getBoolean(KEY_ENABLED, false);
    }

    public static synchronized void setEnabled(Context context, boolean enabled) {
        prefs(context).edit().putBoolean(KEY_ENABLED, enabled).apply();
    }

    /** 알림 권한을 물어본 적이 있는지. 새 기기로 옮기면 다시 물어야 해서 백업되지 않는 이 파일에 둔다. */
    public static synchronized boolean isPermissionAsked(Context context) {
        return prefs(context).getBoolean(KEY_PERMISSION_ASKED, false);
    }

    public static synchronized void setPermissionAsked(Context context) {
        prefs(context).edit().putBoolean(KEY_PERMISSION_ASKED, true).apply();
    }

    public static synchronized int revision(Context context) {
        return prefs(context).getInt(KEY_REVISION, 0);
    }

    public static synchronized AlertState load(Context context) {
        String json = prefs(context).getString(KEY_STATE, null);
        AlertState state = null;
        try {
            state = new Gson().fromJson(json, AlertState.class);
        } catch (JsonParseException ignored) {
            // 깨진 값은 버리고 처음부터 다시 센다.
        }
        if (state == null) state = new AlertState();
        if (state.devices == null) state.devices = new HashMap<>();
        state.devices.values().removeIf(record -> record == null);
        return state;
    }

    /** 읽은 뒤로 reset된 적이 없을 때만 저장한다. 저장했으면 true. */
    public static synchronized boolean saveIfCurrent(Context context, int revision, AlertState state) {
        if (revision != revision(context)) return false;
        // 작업이 끝나면 프로세스가 바로 종료될 수 있어 파일에 쓸 때까지 기다린다.
        return prefs(context).edit().putString(KEY_STATE, new Gson().toJson(state)).commit();
    }

    public static synchronized void reset(Context context) {
        prefs(context).edit()
                .remove(KEY_STATE)
                .putInt(KEY_REVISION, revision(context) + 1)
                .apply();
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }
}
