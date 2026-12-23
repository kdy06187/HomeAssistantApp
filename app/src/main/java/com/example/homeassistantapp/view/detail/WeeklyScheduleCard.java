package com.example.homeassistantapp.view.detail;

import android.view.View;
import android.widget.TextView;

import com.example.homeassistantapp.R;
import com.example.homeassistantapp.dto.WeeklySchedule;
import com.example.homeassistantapp.view.ListScreenState;
import com.example.homeassistantapp.view.WeeklyScheduleLabel;
import com.example.homeassistantapp.view.WeeklyScheduleTime;

import java.time.Instant;
import java.util.List;

/** 상세의 예약 카드. 누르면 이 기기의 예약 목록이 열린다. */
public final class WeeklyScheduleCard {
    private final TextView summary, next;
    private final View retry;

    public WeeklyScheduleCard(View root, Runnable onOpen, Runnable onRetry) {
        summary = root.findViewById(R.id.tvWeeklySummary);
        next = root.findViewById(R.id.tvWeeklyNext);
        retry = root.findViewById(R.id.btnWeeklyRetry);
        root.setOnClickListener(v -> onOpen.run());
        retry.setOnClickListener(v -> onRetry.run());
    }

    /** schedules는 이 기기의 예약만. 받은 적 없으면 null. */
    public void bind(List<WeeklySchedule> schedules, boolean loadFailed, Instant now) {
        ListScreenState state = ListScreenState.of(schedules, loadFailed);
        String nextText = null;
        switch (state) {
            case LOADING:
                summary.setText("불러오는 중…");
                break;
            case LOAD_FAILED:
                summary.setText("예약을 불러오지 못했어요");
                break;
            case EMPTY:
                summary.setText("아직 예약이 없어요");
                break;
            case CONTENT:
                summary.setText(WeeklyScheduleLabel.count(schedules));
                nextText = WeeklyScheduleTime.nextText(schedules, now);
                break;
        }
        next.setText(nextText);
        next.setVisibility(nextText == null ? View.GONE : View.VISIBLE);
        retry.setVisibility(state == ListScreenState.LOAD_FAILED ? View.VISIBLE : View.GONE);
    }
}
