package com.example.homeassistantapp.viewmodel;

import android.os.SystemClock;

import androidx.annotation.NonNull;
import androidx.fragment.app.FragmentActivity;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

import com.example.homeassistantapp.dto.WeeklySchedule;
import com.example.homeassistantapp.dto.WeeklyScheduleListResponse;
import com.example.homeassistantapp.network.ApiError;
import com.example.homeassistantapp.network.ErrorMessages;
import com.example.homeassistantapp.network.RetrofitClient;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** 요일·시각 예약. 상세 카드·목록·편집 화면이 함께 쓴다. 서버가 모든 기기의 예약을 한 번에 주므로 통째로 들고 있다. */
public class WeeklyScheduleViewModel extends ViewModel {
    /** 안내와 기기 목록은 기존 ViewModel을 함께 쓴다. 둘 다 Activity와 수명이 같다. */
    private DeviceViewModel devices;

    // 한 번도 받지 못했으면 null.
    private final MutableLiveData<List<WeeklySchedule>> schedules = new MutableLiveData<>();
    private final MutableLiveData<Boolean> loadFailed = new MutableLiveData<>(false);
    // 요청이 끝날 때마다(성공·실패) 바뀐다. 당겨서 새로고침 표시를 끄는 데 쓴다.
    private final MutableLiveData<Long> loadFinished = new MutableLiveData<>();
    // 늦게 도착한 옛 목록이 새 목록을 덮지 않게 한다.
    private int lastRequest;
    private int lastApplied;

    public LiveData<List<WeeklySchedule>> getSchedules() { return schedules; }
    public LiveData<Boolean> getLoadFailed() { return loadFailed; }
    public LiveData<Long> getLoadFinished() { return loadFinished; }

    public static WeeklyScheduleViewModel of(FragmentActivity activity) {
        ViewModelProvider provider = new ViewModelProvider(activity);
        WeeklyScheduleViewModel viewModel = provider.get(WeeklyScheduleViewModel.class);
        viewModel.devices = provider.get(DeviceViewModel.class);
        return viewModel;
    }

    public void load() {
        load(ok -> { });
    }

    /** after에는 목록을 받았는지가 온다. 받았으면 schedules가 이미 새 값이다. */
    private void load(Consumer<Boolean> after) {
        int request = ++lastRequest;
        // 받은 적 없이 다시 시도하면 실패 화면 대신 불러오는 중을 보인다.
        if (schedules.getValue() == null) loadFailed.setValue(false);
        RetrofitClient.getApi().getWeeklySchedules().enqueue(new Callback<WeeklyScheduleListResponse>() {
            @Override
            public void onResponse(@NonNull Call<WeeklyScheduleListResponse> call,
                                   @NonNull Response<WeeklyScheduleListResponse> response) {
                WeeklyScheduleListResponse body = response.body();
                boolean ok = response.isSuccessful() && body != null && body.schedules != null;
                if (ok) {
                    if (request > lastApplied) {
                        lastApplied = request;
                        schedules.setValue(new ArrayList<>(body.schedules));
                    }
                } else if (schedules.getValue() != null && !response.isSuccessful()
                        && !ErrorMessages.isUnauthorized(response.code())) {
                    devices.post(Notice.brief("예약을 불러오지 못했어요. "
                            + ErrorMessages.describe(ApiError.from(response))));
                }
                finishLoad(ok, after);
            }

            @Override
            public void onFailure(@NonNull Call<WeeklyScheduleListResponse> call, @NonNull Throwable t) {
                // 안내는 화면 위 연결 배너가 한다.
                finishLoad(false, after);
            }
        });
    }

    private void finishLoad(boolean ok, Consumer<Boolean> after) {
        loadFailed.setValue(!ok);
        loadFinished.setValue(SystemClock.elapsedRealtime());
        after.accept(ok);
    }
}
