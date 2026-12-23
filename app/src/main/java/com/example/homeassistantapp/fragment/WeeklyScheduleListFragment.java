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
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.example.homeassistantapp.R;
import com.example.homeassistantapp.dto.Device;
import com.example.homeassistantapp.dto.WeeklySchedule;
import com.example.homeassistantapp.network.ConnectionState;
import com.example.homeassistantapp.network.RetrofitClient;
import com.example.homeassistantapp.view.ListFailureText;
import com.example.homeassistantapp.view.ListScreenState;
import com.example.homeassistantapp.view.WeeklyScheduleAdapter;
import com.example.homeassistantapp.view.WeeklyScheduleLabel;
import com.example.homeassistantapp.view.WeeklyScheduleTime;
import com.example.homeassistantapp.viewmodel.DeviceViewModel;
import com.example.homeassistantapp.viewmodel.WeeklyScheduleViewModel;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.button.MaterialButton;

import java.time.Instant;
import java.time.ZoneId;
import java.util.List;

/** 한 기기의 요일·시각 예약 목록(전체 화면). */
public class WeeklyScheduleListFragment extends Fragment {
    private static final String ARG_DEVICE_ID = "deviceId";

    private DeviceViewModel deviceViewModel;
    private WeeklyScheduleViewModel viewModel;
    private String deviceId;
    private boolean closing;
    private ListFailureText failure = ListFailureText.of(ConnectionState.Kind.OK);

    public static void open(FragmentActivity activity, String deviceId) {
        FragmentManager fm = activity.getSupportFragmentManager();
        if (fm.isStateSaved()
                || fm.findFragmentById(R.id.fragmentContainer) instanceof WeeklyScheduleListFragment) return;
        WeeklyScheduleListFragment fragment = new WeeklyScheduleListFragment();
        Bundle args = new Bundle();
        args.putString(ARG_DEVICE_ID, deviceId);
        fragment.setArguments(args);
        fm.beginTransaction()
                .setReorderingAllowed(true)
                .replace(R.id.fragmentContainer, fragment)
                .addToBackStack(null)
                .commit();
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_weekly_schedule_list, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        deviceViewModel = new ViewModelProvider(requireActivity()).get(DeviceViewModel.class);
        viewModel = WeeklyScheduleViewModel.of(requireActivity());
        deviceId = requireArguments().getString(ARG_DEVICE_ID);

        MaterialToolbar toolbar = view.findViewById(R.id.weeklyToolbar);
        toolbar.setNavigationOnClickListener(v -> close());

        RecyclerView list = view.findViewById(R.id.recyclerWeekly);
        list.setLayoutManager(new LinearLayoutManager(getContext()));
        WeeklyScheduleAdapter adapter = new WeeklyScheduleAdapter(new WeeklyScheduleAdapter.Listener() {
            @Override
            public void onEdit(WeeklySchedule schedule) {
                WeeklyScheduleEditFragment.openEdit(requireActivity(), schedule);
            }

            @Override
            public void onToggle(WeeklySchedule schedule, boolean enabled) {
                viewModel.toggle(schedule, enabled);
            }
        });
        list.setAdapter(adapter);
        viewModel.getPending().observe(getViewLifecycleOwner(), adapter::setPending);
        view.findViewById(R.id.fabWeeklyAdd).setOnClickListener(v -> add());
        view.findViewById(R.id.btnWeeklyEmptyAdd).setOnClickListener(v -> add());

        SwipeRefreshLayout swipe = view.findViewById(R.id.swipeWeekly);
        swipe.setOnRefreshListener(() -> {
            viewModel.load();
            // 오프라인 안내도 함께 새로 고친다.
            deviceViewModel.fetchDevices();
        });
        viewModel.getLoadFinished().observe(getViewLifecycleOwner(), done -> swipe.setRefreshing(false));

        view.findViewById(R.id.cardWeeklyZone).setVisibility(
                WeeklyScheduleTime.phoneDiffers(ZoneId.systemDefault(), Instant.now()) ? View.VISIBLE : View.GONE);

        MaterialButton retry = view.findViewById(R.id.btnWeeklyLoadRetry);
        retry.setOnClickListener(v -> {
            if (failure.action == ListFailureText.Action.OPEN_SETTINGS) {
                BottomNavigationView nav = requireActivity().findViewById(R.id.bottomNavigation);
                nav.setSelectedItemId(R.id.nav_settings);
            } else {
                viewModel.load();
            }
        });

        viewModel.getSchedules().observe(getViewLifecycleOwner(), all -> {
            List<WeeklySchedule> mine = WeeklyScheduleLabel.forDevice(all, deviceId);
            if (mine != null) adapter.submit(mine);
            TextView total = view.findViewById(R.id.tvWeeklyTotal);
            total.setText(WeeklyScheduleLabel.total(all));
            total.setVisibility(total.length() == 0 ? View.GONE : View.VISIBLE);
            renderState();
        });
        viewModel.getLoadFailed().observe(getViewLifecycleOwner(), failed -> renderState());
        RetrofitClient.getConnectionState().observe(getViewLifecycleOwner(), kind -> {
            renderState();
            // 배너의 "다시 시도"는 기기 목록만 다시 받는다. 연결이 돌아왔으면 못 받은 예약도 받는다.
            if (kind == ConnectionState.Kind.OK && Boolean.TRUE.equals(viewModel.getLoadFailed().getValue())) {
                viewModel.load();
            }
        });

        deviceViewModel.getDeviceList().observe(getViewLifecycleOwner(), devices -> {
            if (devices == null) return;
            Device device = find(devices, deviceId);
            if (device == null) {
                close();
                return;
            }
            toolbar.setTitle(device.getName() + " 예약");
            view.findViewById(R.id.cardWeeklyOffline)
                    .setVisibility("OFFLINE".equals(device.getState()) ? View.VISIBLE : View.GONE);
        });
        // 앱이 종료됐다 이 화면으로 복원되면 기기 목록이 비어 있다.
        if (deviceViewModel.getDeviceList().getValue() == null) deviceViewModel.fetchDevices();
    }

    @Override
    public void onStart() {
        super.onStart();
        viewModel.load();
    }

    private void add() {
        if (WeeklyScheduleLabel.isFull(viewModel.getSchedules().getValue())) {
            new AlertDialog.Builder(requireContext())
                    .setTitle("예약이 가득 찼어요")
                    .setMessage(viewModel.limitMessage())
                    .setPositiveButton("확인", null)
                    .show();
            return;
        }
        WeeklyScheduleEditFragment.openNew(requireActivity(), deviceId);
    }

    private void renderState() {
        View view = getView();
        if (view == null) return;
        ListScreenState state = ListScreenState.of(
                WeeklyScheduleLabel.forDevice(viewModel.getSchedules().getValue(), deviceId),
                Boolean.TRUE.equals(viewModel.getLoadFailed().getValue()));
        show(view, R.id.weeklyLoading, state == ListScreenState.LOADING);
        show(view, R.id.weeklyEmpty, state == ListScreenState.EMPTY);
        show(view, R.id.weeklyLoadFailed, state == ListScreenState.LOAD_FAILED);
        show(view, R.id.recyclerWeekly, state == ListScreenState.CONTENT);
        // 빈 목록에는 자기 추가 버튼이 있다.
        show(view, R.id.fabWeeklyAdd, state == ListScreenState.CONTENT);
        failure = ListFailureText.of(RetrofitClient.getConnectionState().getValue());
        ((TextView) view.findViewById(R.id.tvWeeklyFailedBody)).setText(failure.body);
        MaterialButton retry = view.findViewById(R.id.btnWeeklyLoadRetry);
        retry.setText(failure.buttonLabel);
        retry.setIconResource(failure.action == ListFailureText.Action.OPEN_SETTINGS
                ? R.drawable.ic_settings : R.drawable.ic_refresh);
    }

    private static void show(View root, int id, boolean visible) {
        root.findViewById(id).setVisibility(visible ? View.VISIBLE : View.GONE);
    }

    private void close() {
        if (closing || !isAdded()) return;
        closing = true;
        getParentFragmentManager().popBackStack();
    }

    private static Device find(List<Device> devices, String id) {
        for (Device device : devices) {
            if (id != null && id.equals(device.getId())) return device;
        }
        return null;
    }
}
