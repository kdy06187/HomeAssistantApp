package com.example.homeassistantapp.alert;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

import com.example.homeassistantapp.MainActivity;
import com.example.homeassistantapp.R;

import java.util.List;

/** 오프라인 알림을 띄우고 지운다. */
public final class OfflineNotifier {
    private static final String CHANNEL_ID = "offline_alert";
    // 번호는 하나로 두고 태그로 기기를 구분한다. 태그가 같으면 새로 쌓이지 않고 바뀐다.
    private static final int NOTIFICATION_ID = 1;
    private static final String SERVER_TAG = "server";
    private static final String DEVICE_TAG_PREFIX = "device:";

    private OfflineNotifier() {}

    /** 앱 알림이 허용돼 있고, 이 채널만 따로 꺼 두지도 않았으면 true. */
    public static boolean canNotify(Context context) {
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return false;
        NotificationChannel channel = systemManager(context).getNotificationChannel(CHANNEL_ID);
        return channel == null || channel.getImportance() != NotificationManager.IMPORTANCE_NONE;
    }

    public static void apply(Context context, List<AlertAction> actions) {
        for (AlertAction action : actions) {
            switch (action.kind) {
                case NOTIFY_DEVICE:
                case NOTIFY_SERVER:
                    show(context, action);
                    break;
                case CLEAR_DEVICE:
                case CLEAR_SERVER:
                    NotificationManagerCompat.from(context).cancel(tagOf(action), NOTIFICATION_ID);
                    break;
            }
        }
    }

    /** 이 앱이 띄우는 알림은 오프라인 알림뿐이라 모두 지운다. */
    public static void clearAll(Context context) {
        NotificationManagerCompat.from(context).cancelAll();
    }

    private static void show(Context context, AlertAction action) {
        createChannel(context);
        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification_offline)
                .setContentTitle(action.title())
                .setContentText(action.text())
                .setStyle(new NotificationCompat.BigTextStyle().bigText(action.text()))
                .setContentIntent(openAppIntent(context))
                .setOnlyAlertOnce(true)
                .setAutoCancel(true);
        try {
            NotificationManagerCompat.from(context).notify(tagOf(action), NOTIFICATION_ID, builder.build());
        } catch (SecurityException ignored) {
            // 확인하는 사이에 알림 권한이 꺼졌다. 설정 화면이 권한 안내를 보인다.
        }
    }

    private static void createChannel(Context context) {
        systemManager(context).createNotificationChannel(new NotificationChannel(
                CHANNEL_ID, "오프라인 알림", NotificationManager.IMPORTANCE_DEFAULT));
    }

    // 런처와 같은 인텐트여야 이미 열린 앱이 새 화면을 겹치지 않고 그대로 앞으로 나온다.
    private static PendingIntent openAppIntent(Context context) {
        Intent intent = new Intent(context, MainActivity.class)
                .setAction(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_LAUNCHER)
                .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
        return PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_IMMUTABLE);
    }

    private static String tagOf(AlertAction action) {
        return action.deviceId != null ? DEVICE_TAG_PREFIX + action.deviceId : SERVER_TAG;
    }

    private static NotificationManager systemManager(Context context) {
        return context.getSystemService(NotificationManager.class);
    }
}
