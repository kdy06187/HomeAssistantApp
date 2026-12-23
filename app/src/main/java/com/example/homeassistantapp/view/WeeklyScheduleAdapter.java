package com.example.homeassistantapp.view;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.homeassistantapp.R;
import com.example.homeassistantapp.dto.WeeklySchedule;
import com.google.android.material.color.MaterialColors;
import com.google.android.material.materialswitch.MaterialSwitch;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/** 한 기기의 예약 목록. */
public class WeeklyScheduleAdapter extends RecyclerView.Adapter<WeeklyScheduleAdapter.Holder> {
    public interface Listener {
        void onEdit(WeeklySchedule schedule);
        void onToggle(WeeklySchedule schedule, boolean enabled);
    }

    private final Listener listener;
    private List<WeeklySchedule> schedules = new ArrayList<>();
    private Map<Long, Boolean> pending = Collections.emptyMap();

    public WeeklyScheduleAdapter(Listener listener) {
        this.listener = listener;
    }

    public void submit(List<WeeklySchedule> schedules) {
        this.schedules = schedules;
        notifyDataSetChanged();
    }

    /** 응답을 기다리는 예약 번호와 스위치 위치. */
    public void setPending(Map<Long, Boolean> pending) {
        this.pending = pending;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_weekly_schedule, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        WeeklySchedule schedule = schedules.get(position);
        holder.time.setText(schedule.time);
        holder.command.setText(WeeklyScheduleLabel.command(schedule.command));
        holder.days.setText(WeeklyScheduleLabel.days(schedule.days));
        WeeklyScheduleResult result = WeeklyScheduleResult.of(schedule.lastRunDate, schedule.lastResult);
        holder.result.setText(result.text);
        holder.result.setTextColor(MaterialColors.getColor(holder.result, result.failed
                ? androidx.appcompat.R.attr.colorError
                : com.google.android.material.R.attr.colorOnSurfaceVariant));
        int color = MaterialColors.getColor(holder.time, schedule.enabled
                ? com.google.android.material.R.attr.colorOnSurface
                : com.google.android.material.R.attr.colorOnSurfaceVariant);
        holder.time.setTextColor(color);
        holder.command.setTextColor(color);
        holder.days.setTextColor(color);

        Boolean waiting = pending.get(schedule.scheduleId);
        // 값을 맞추는 동안 사용자가 누른 것으로 알지 않게 리스너를 뗀다.
        holder.toggle.setOnCheckedChangeListener(null);
        holder.toggle.setChecked(waiting != null ? waiting : schedule.enabled);
        holder.toggle.setEnabled(waiting == null);
        holder.toggle.setContentDescription(WeeklyScheduleLabel.days(schedule.days) + " " + schedule.time + " "
                + WeeklyScheduleLabel.command(schedule.command) + " 예약 사용");
        holder.toggle.setOnCheckedChangeListener((button, checked) -> listener.onToggle(schedule, checked));
        holder.itemView.setOnClickListener(v -> listener.onEdit(schedule));
        holder.itemView.setEnabled(waiting == null);
    }

    @Override
    public int getItemCount() {
        return schedules.size();
    }

    public static class Holder extends RecyclerView.ViewHolder {
        final TextView time, command, days, result;
        final MaterialSwitch toggle;

        Holder(@NonNull View view) {
            super(view);
            time = view.findViewById(R.id.tvWeeklyTime);
            command = view.findViewById(R.id.tvWeeklyCommand);
            days = view.findViewById(R.id.tvWeeklyDays);
            result = view.findViewById(R.id.tvWeeklyResult);
            toggle = view.findViewById(R.id.switchWeekly);
        }
    }
}
