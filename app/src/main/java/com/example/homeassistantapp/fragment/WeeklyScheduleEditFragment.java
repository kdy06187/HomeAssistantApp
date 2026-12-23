package com.example.homeassistantapp.fragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.fragment.app.FragmentManager;
import androidx.lifecycle.ViewModelProvider;

import com.example.homeassistantapp.R;
import com.example.homeassistantapp.dto.Device;
import com.example.homeassistantapp.dto.WeeklySchedule;
import com.example.homeassistantapp.dto.WeeklyScheduleRequest;
import com.example.homeassistantapp.view.WeeklyScheduleLabel;
import com.example.homeassistantapp.view.WeeklyScheduleTime;
import com.example.homeassistantapp.viewmodel.DeviceViewModel;
import com.example.homeassistantapp.viewmodel.WeeklyScheduleSave;
import com.example.homeassistantapp.viewmodel.WeeklyScheduleViewModel;
import com.example.homeassistantapp.viewmodel.WeeklyScheduleViewModel.EditState;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.color.MaterialColors;
import com.google.android.material.timepicker.MaterialTimePicker;
import com.google.android.material.timepicker.TimeFormat;

import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** 예약 추가·수정(전체 화면). 켜기/끄기·시각·요일을 고른다. */
public class WeeklyScheduleEditFragment extends Fragment {
    private static final String ARG_DEVICE_ID = "deviceId";
    private static final String ARG_SCHEDULE_ID = "scheduleId";
    private static final String ARG_ENABLED = "enabled";
    // 처음 값(인자)과 고치던 값(회전 때 저장)에 같은 이름을 쓴다.
    private static final String KEY_COMMAND = "command";
    private static final String KEY_TIME = "time";
    private static final String KEY_DAYS = "days";
    private static final String STATE_EDIT_KEY = "editKey";
    private static final String TAG_TIME_PICKER = "weeklyTimePicker";
    private static final int[] DAY_BUTTONS = {R.id.btnDayMon, R.id.btnDayTue, R.id.btnDayWed, R.id.btnDayThu,
            R.id.btnDayFri, R.id.btnDaySat, R.id.btnDaySun};

    private DeviceViewModel deviceViewModel;
    private WeeklyScheduleViewModel viewModel;
    private String deviceId;
    private long scheduleId;
    private String editKey;
    private boolean closing;

    private String command;
    private String time;
    private final Set<String> days = new HashSet<>();

    public static void openNew(FragmentActivity activity, String deviceId) {
        WeeklySchedule initial = new WeeklySchedule();
        initial.scheduleId = WeeklyScheduleViewModel.NEW;
        initial.deviceId = deviceId;
        initial.command = "ON";
        initial.time = "07:00";
        initial.enabled = true;
        openEdit(activity, initial);
    }

    public static void openEdit(FragmentActivity activity, WeeklySchedule schedule) {
        FragmentManager fm = activity.getSupportFragmentManager();
        if (fm.isStateSaved()
                || fm.findFragmentById(R.id.fragmentContainer) instanceof WeeklyScheduleEditFragment) return;
        Bundle args = new Bundle();
        args.putString(ARG_DEVICE_ID, schedule.deviceId);
        args.putLong(ARG_SCHEDULE_ID, schedule.scheduleId);
        args.putBoolean(ARG_ENABLED, schedule.enabled);
        args.putString(KEY_COMMAND, schedule.command);
        args.putString(KEY_TIME, schedule.time);
        args.putStringArrayList(KEY_DAYS, new ArrayList<>(WeeklyScheduleLabel.inOrder(schedule.days)));
        WeeklyScheduleEditFragment fragment = new WeeklyScheduleEditFragment();
        fragment.setArguments(args);
        fm.beginTransaction()
                .setReorderingAllowed(true)
                .replace(R.id.fragmentContainer, fragment)
                .addToBackStack(null)
                .commit();
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Bundle args = requireArguments();
        deviceId = args.getString(ARG_DEVICE_ID);
        scheduleId = args.getLong(ARG_SCHEDULE_ID);
        editKey = savedInstanceState != null ? savedInstanceState.getString(STATE_EDIT_KEY)
                : UUID.randomUUID().toString();
        Bundle values = savedInstanceState != null ? savedInstanceState : args;
        command = values.getString(KEY_COMMAND);
        time = values.getString(KEY_TIME);
        days.addAll(values.getStringArrayList(KEY_DAYS));
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_weekly_schedule_edit, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        deviceViewModel = new ViewModelProvider(requireActivity()).get(DeviceViewModel.class);
        viewModel = WeeklyScheduleViewModel.of(requireActivity());
        boolean isNew = scheduleId == WeeklyScheduleViewModel.NEW;

        MaterialToolbar toolbar = view.findViewById(R.id.weeklyEditToolbar);
        toolbar.setTitle(isNew ? "예약 추가" : "예약 수정");
        toolbar.setNavigationOnClickListener(v -> close());

        MaterialButtonToggleGroup commands = view.findViewById(R.id.toggleWeeklyCommand);
        commands.check("OFF".equals(command) ? R.id.btnCommandOff : R.id.btnCommandOn);
        commands.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked) return;
            command = checkedId == R.id.btnCommandOff ? "OFF" : "ON";
            render();
        });

        view.findViewById(R.id.cardPickTime).setOnClickListener(v -> pickTime());
        // 회전하면 시스템이 시각 창을 되살리지만 "확인" 연결은 사라진다.
        MaterialTimePicker restored = (MaterialTimePicker) getChildFragmentManager().findFragmentByTag(TAG_TIME_PICKER);
        if (restored != null) listenTo(restored);

        for (int i = 0; i < DAY_BUTTONS.length; i++) {
            String day = WeeklyScheduleLabel.DAYS.get(i);
            MaterialButton button = view.findViewById(DAY_BUTTONS[i]);
            button.setChecked(days.contains(day));
            button.addOnCheckedChangeListener((b, isChecked) -> {
                if (isChecked) {
                    days.add(day);
                } else {
                    days.remove(day);
                }
                view.findViewById(R.id.tvDaysError).setVisibility(View.GONE);
                render();
            });
        }
        view.findViewById(R.id.btnPickAll).setOnClickListener(v -> pickDays(WeeklyScheduleLabel.DAYS));
        view.findViewById(R.id.btnPickWeekdays).setOnClickListener(v -> pickDays(WeeklyScheduleLabel.WEEKDAYS));
        view.findViewById(R.id.btnPickWeekend).setOnClickListener(v -> pickDays(WeeklyScheduleLabel.WEEKEND));

        show(R.id.cardEditZone, WeeklyScheduleTime.phoneDiffers(ZoneId.systemDefault(), Instant.now()));
        show(R.id.btnWeeklyDelete, !isNew);
        view.findViewById(R.id.btnWeeklySave).setOnClickListener(v -> save());
        view.findViewById(R.id.btnWeeklyDelete).setOnClickListener(v -> confirmDelete());

        viewModel.getEditState().observe(getViewLifecycleOwner(), state -> {
            boolean sending = state != null && state.phase == EditState.Phase.SENDING;
            view.findViewById(R.id.btnWeeklySave).setEnabled(!sending);
            view.findViewById(R.id.btnWeeklyDelete).setEnabled(!sending);
            if (state != null && state.key.equals(editKey) && state.phase == EditState.Phase.DONE) close();
        });
        viewModel.getSchedules().observe(getViewLifecycleOwner(), all -> {
            show(R.id.cardEditDisabled, !isEnabled());
            render();
        });
        deviceViewModel.getDeviceList().observe(getViewLifecycleOwner(), devices -> {
            if (devices != null && deviceIn(devices) == null) close();
        });
        // 앱이 종료됐다 이 화면으로 복원되면 기기 목록이 비어 있다.
        if (deviceViewModel.getDeviceList().getValue() == null) deviceViewModel.fetchDevices();
        render();
    }

    @Override
    public void onResume() {
        super.onResume();
        // 화면을 떠난 사이 다음 실행이 지났을 수 있다.
        render();
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_EDIT_KEY, editKey);
        outState.putString(KEY_COMMAND, command);
        outState.putString(KEY_TIME, time);
        outState.putStringArrayList(KEY_DAYS, new ArrayList<>(WeeklyScheduleLabel.inOrder(days)));
    }

    private void render() {
        View view = getView();
        if (view == null) return;
        show(R.id.cardOffWarning, "OFF".equals(command));
        ((TextView) view.findViewById(R.id.tvPickedTime)).setText(time);
        view.findViewById(R.id.cardPickTime).setContentDescription("시각 " + time + ", 바꾸기");
        String next = WeeklyScheduleTime.nextText(command, time, days, Instant.now());
        ((TextView) view.findViewById(R.id.tvNextRun)).setText(next);
        // 꺼진 예약은 실행되지 않으므로 다음 실행을 말하지 않는다.
        show(R.id.cardNextRun, next != null && isEnabled());
    }

    private void show(int id, boolean visible) {
        requireView().findViewById(id).setVisibility(visible ? View.VISIBLE : View.GONE);
    }

    /** 수정해도 켜짐 여부는 바꾸지 않는다. 목록에 있으면 그 값이 가장 새 값이다. */
    private boolean isEnabled() {
        WeeklySchedule current = viewModel.find(scheduleId);
        return current != null ? current.enabled : requireArguments().getBoolean(ARG_ENABLED);
    }

    private void pickDays(List<String> picked) {
        for (int i = 0; i < DAY_BUTTONS.length; i++) {
            MaterialButton button = requireView().findViewById(DAY_BUTTONS[i]);
            button.setChecked(picked.contains(WeeklyScheduleLabel.DAYS.get(i)));
        }
    }

    private void pickTime() {
        FragmentManager fm = getChildFragmentManager();
        if (fm.isStateSaved() || fm.findFragmentByTag(TAG_TIME_PICKER) != null) return;
        LocalTime current = WeeklyScheduleTime.parse(time);
        MaterialTimePicker picker = new MaterialTimePicker.Builder()
                .setTimeFormat(TimeFormat.CLOCK_24H)
                .setHour(current == null ? 7 : current.getHour())
                .setMinute(current == null ? 0 : current.getMinute())
                .setTitleText("예약 시각")
                .setPositiveButtonText("확인")
                .setNegativeButtonText("취소")
                .build();
        listenTo(picker);
        picker.show(fm, TAG_TIME_PICKER);
    }

    private void listenTo(MaterialTimePicker picker) {
        picker.addOnPositiveButtonClickListener(v -> {
            time = WeeklyScheduleTime.format(picker.getHour(), picker.getMinute());
            render();
        });
    }

    private void save() {
        String problem = WeeklyScheduleSave.problem(days);
        TextView error = requireView().findViewById(R.id.tvDaysError);
        error.setText(problem);
        error.setVisibility(problem == null ? View.GONE : View.VISIBLE);
        if (problem != null) return;
        viewModel.save(editKey, scheduleId, new WeeklyScheduleRequest(deviceId, command, time,
                WeeklyScheduleLabel.inOrder(days), isEnabled()));
    }

    private void confirmDelete() {
        // 고치던 값이 아니라 서버에 있는 예약을 말해야 한다.
        WeeklySchedule saved = viewModel.find(scheduleId);
        if (saved == null) {
            saved = new WeeklySchedule();
            saved.command = requireArguments().getString(KEY_COMMAND);
            saved.time = requireArguments().getString(KEY_TIME);
            saved.days = requireArguments().getStringArrayList(KEY_DAYS);
        }
        List<Device> devices = deviceViewModel.getDeviceList().getValue();
        Device device = devices == null ? null : deviceIn(devices);
        AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setTitle("예약 삭제")
                .setMessage(WeeklyScheduleLabel.deleteMessage(device == null ? null : device.getName(), saved))
                .setPositiveButton("삭제", (d, which) -> viewModel.delete(editKey, scheduleId))
                .setNegativeButton("취소", null)
                .show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(
                MaterialColors.getColor(dialog.getButton(AlertDialog.BUTTON_POSITIVE),
                        androidx.appcompat.R.attr.colorError));
    }

    private Device deviceIn(List<Device> devices) {
        for (Device device : devices) {
            if (deviceId.equals(device.getId())) return device;
        }
        return null;
    }

    private void close() {
        if (closing || !isAdded()) return;
        closing = true;
        getParentFragmentManager().popBackStack();
    }
}
