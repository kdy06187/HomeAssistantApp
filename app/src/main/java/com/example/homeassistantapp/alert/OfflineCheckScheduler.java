package com.example.homeassistantapp.alert;

import android.content.Context;
import android.net.NetworkCapabilities;
import android.net.NetworkRequest;

import androidx.work.Constraints;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;

import java.util.concurrent.TimeUnit;

/** 오프라인 확인을 켜고 끈다. */
public final class OfflineCheckScheduler {
    private static final String WORK_NAME = "offline_check";
    private static final long INTERVAL_MINUTES = 15;

    private OfflineCheckScheduler() {}

    public static void enable(Context context) {
        AlertStateStore.setEnabled(context, true);
        AlertStateStore.reset(context);
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME, ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE, periodicRequest());
    }

    public static void disable(Context context) {
        AlertStateStore.setEnabled(context, false);
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME);
        forgetPast(context);
    }

    /** 이전 서버에서 센 실패와 띄운 알림은 새 주소와 상관없다. */
    public static void onServerAddressChanged(Context context) {
        forgetPast(context);
    }

    // 상태를 먼저 지워야, 돌고 있던 확인이 알림을 지운 뒤에 다시 띄우지 않는다.
    private static void forgetPast(Context context) {
        AlertStateStore.reset(context);
        OfflineNotifier.clearAll(context);
    }

    private static PeriodicWorkRequest periodicRequest() {
        NetworkRequest wifi = new NetworkRequest.Builder()
                .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
                .build();
        // Android 8은 Wi-Fi 조건을 쓸 수 없어 CONNECTED로 깨어난 뒤 작업 안에서 Wi-Fi인지 본다.
        Constraints constraints = new Constraints.Builder()
                .setRequiredNetworkRequest(wifi, NetworkType.CONNECTED)
                .build();
        return new PeriodicWorkRequest.Builder(OfflineCheckWorker.class, INTERVAL_MINUTES, TimeUnit.MINUTES)
                .setConstraints(constraints)
                .build();
    }
}
