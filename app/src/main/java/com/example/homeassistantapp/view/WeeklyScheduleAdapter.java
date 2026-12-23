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

import java.util.ArrayList;
import java.util.List;

/** 한 기기의 예약 목록. */
public class WeeklyScheduleAdapter extends RecyclerView.Adapter<WeeklyScheduleAdapter.Holder> {
    private List<WeeklySchedule> schedules = new ArrayList<>();

    public void submit(List<WeeklySchedule> schedules) {
        this.schedules = schedules;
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
    }

    @Override
    public int getItemCount() {
        return schedules.size();
    }

    public static class Holder extends RecyclerView.ViewHolder {
        final TextView time, command, days, result;

        Holder(@NonNull View view) {
            super(view);
            time = view.findViewById(R.id.tvWeeklyTime);
            command = view.findViewById(R.id.tvWeeklyCommand);
            days = view.findViewById(R.id.tvWeeklyDays);
            result = view.findViewById(R.id.tvWeeklyResult);
        }
    }
}
