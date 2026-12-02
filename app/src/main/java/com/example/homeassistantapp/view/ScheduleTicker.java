package com.example.homeassistantapp.view;

import android.os.Handler;
import android.os.Looper;

/** 예약 남은 초를 1초마다 고치는 타이머. 예약이 있고 화면이 보일 때만 돈다. */
public final class ScheduleTicker {
    private static final long INTERVAL_MS = 1_000L;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable onTick;
    private final Runnable loop = new Runnable() {
        @Override
        public void run() {
            onTick.run();
            if (running) handler.postDelayed(this, INTERVAL_MS);
        }
    };
    private boolean running;

    public ScheduleTicker(Runnable onTick) {
        this.onTick = onTick;
    }

    /** active면 돌기 시작(이미 돌면 그대로), 아니면 멈춘다. */
    public void update(boolean active) {
        if (active == running) return;
        running = active;
        handler.removeCallbacks(loop);
        if (active) handler.postDelayed(loop, INTERVAL_MS);
    }

    public void stop() {
        update(false);
    }
}
