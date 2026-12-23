package com.example.homeassistantapp.viewmodel;

import android.os.SystemClock;

import androidx.annotation.NonNull;
import androidx.fragment.app.FragmentActivity;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

import com.example.homeassistantapp.dto.DeleteWeeklyScheduleResponse;
import com.example.homeassistantapp.dto.Device;
import com.example.homeassistantapp.dto.WeeklySchedule;
import com.example.homeassistantapp.dto.WeeklyScheduleListResponse;
import com.example.homeassistantapp.dto.WeeklyScheduleRequest;
import com.example.homeassistantapp.network.ApiError;
import com.example.homeassistantapp.network.ConnectionState;
import com.example.homeassistantapp.network.ErrorMessages;
import com.example.homeassistantapp.network.RetrofitClient;
import com.example.homeassistantapp.view.WeeklyScheduleLabel;
import com.example.homeassistantapp.view.WeeklyScheduleTime;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** 요일·시각 예약. 상세 카드·목록·편집 화면이 함께 쓴다. 서버가 모든 기기의 예약을 한 번에 주므로 통째로 들고 있다. */
public class WeeklyScheduleViewModel extends ViewModel {
    public static final long NEW = 0;

    /** 편집 화면 하나의 저장·삭제 진행. key로 어느 화면의 것인지 가린다. */
    public static final class EditState {
        public enum Phase { SENDING, FAILED, DONE }

        public final String key;
        public final Phase phase;

        EditState(String key, Phase phase) {
            this.key = key;
            this.phase = phase;
        }
    }

    /** 응답을 받지 못해 만들어졌는지 모르는 추가 요청. */
    private static final class UnconfirmedAdd {
        final String key;
        final Set<Long> idsBefore;
        final WeeklyScheduleRequest request;

        UnconfirmedAdd(String key, Set<Long> idsBefore, WeeklyScheduleRequest request) {
            this.key = key;
            this.idsBefore = idsBefore;
            this.request = request;
        }
    }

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

    // 응답을 기다리는 예약 번호 → 스위치를 둘 위치. 그동안 그 줄은 누를 수 없다.
    private final MutableLiveData<Map<Long, Boolean>> pending = new MutableLiveData<>(new HashMap<>());
    private final MutableLiveData<EditState> editState = new MutableLiveData<>();
    private UnconfirmedAdd unconfirmed;
    // 응답을 못 받았지만 만들어진 것을 확인한 예약. 그 편집 화면의 다음 저장은 추가가 아니라 이 예약의 수정이다.
    private String addedKey;
    private long addedId;

    public LiveData<Map<Long, Boolean>> getPending() { return pending; }
    public LiveData<EditState> getEditState() { return editState; }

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
        load(null);
    }

    /** 배너의 "다시 시도"는 기기 목록만 다시 받는다. 연결이 돌아왔으면 못 받은 예약도 받는다. */
    public void onConnection(ConnectionState.Kind kind) {
        if (kind == ConnectionState.Kind.OK && Boolean.TRUE.equals(loadFailed.getValue())) load();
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
                    if (request <= lastApplied && after != null) {
                        // 그사이 다른 예약이 바뀌어 이 목록은 못 쓴다. 옛 값으로 판단하지 않게 다시 받는다.
                        load(after);
                        return;
                    }
                    if (request > lastApplied) {
                        lastApplied = request;
                        schedules.setValue(new ArrayList<>(body.schedules));
                    }
                } else if (schedules.getValue() != null && !response.isSuccessful()
                        && !ErrorMessages.isUnauthorized(response.code())) {
                    devices.post(Notice.brief("예약을 불러오지 못했어요. "
                            + ErrorMessages.describe(ApiError.from(response))));
                }
                finishLoad(request, ok, after);
            }

            @Override
            public void onFailure(@NonNull Call<WeeklyScheduleListResponse> call, @NonNull Throwable t) {
                // 안내는 화면 위 연결 배너가 한다.
                finishLoad(request, false, after);
            }
        });
    }

    private void finishLoad(int request, boolean ok, Consumer<Boolean> after) {
        // 늦게 도착한 옛 실패가 이미 받은 새 목록을 실패로 바꾸지 않게 한다.
        if (ok || request > lastApplied) loadFailed.setValue(!ok);
        loadFinished.setValue(SystemClock.elapsedRealtime());
        if (after != null) after.accept(ok);
    }

    public WeeklySchedule find(long scheduleId) {
        return WeeklyScheduleSave.find(schedules.getValue(), scheduleId);
    }

    /** 가득 찼을 때 보일 안내. 기기별 개수를 함께 말한다. */
    public String limitMessage() {
        Map<String, String> names = new HashMap<>();
        List<Device> list = devices.getDeviceList().getValue();
        if (list != null) {
            for (Device device : list) names.put(device.getId(), device.getName());
        }
        return WeeklyScheduleLabel.limitMessage(schedules.getValue(), names);
    }

    public void toggle(WeeklySchedule schedule, boolean enabled) {
        long id = schedule.scheduleId;
        if (pending.getValue().containsKey(id)) return;
        setPending(id, enabled);
        sendUpdate(id, WeeklyScheduleRequest.withEnabled(schedule, enabled), done -> setPending(id, null));
    }

    /** 편집 화면의 저장. scheduleId가 NEW면 추가. 다른 저장·삭제가 진행 중이면 무시한다. */
    public void save(String key, long scheduleId, WeeklyScheduleRequest request) {
        if (isSending()) return;
        editState.setValue(new EditState(key, EditState.Phase.SENDING));
        if (scheduleId == NEW && key.equals(addedKey)) {
            updateFromEdit(key, addedId, request);
        } else if (scheduleId == NEW) {
            startAdd(key, request);
        } else {
            updateFromEdit(key, scheduleId, request);
        }
    }

    public void delete(String key, long scheduleId) {
        if (isSending()) return;
        editState.setValue(new EditState(key, EditState.Phase.SENDING));
        lockRow(scheduleId, true);
        RetrofitClient.getApi().deleteWeeklySchedule(scheduleId).enqueue(new Callback<DeleteWeeklyScheduleResponse>() {
            @Override
            public void onResponse(@NonNull Call<DeleteWeeklyScheduleResponse> call,
                                   @NonNull Response<DeleteWeeklyScheduleResponse> response) {
                if (response.isSuccessful()) {
                    onDeleted();
                } else {
                    finish(handleError("삭제하지 못했어요. ", ApiError.from(response)));
                }
            }

            @Override
            public void onFailure(@NonNull Call<DeleteWeeklyScheduleResponse> call, @NonNull Throwable t) {
                load(ok -> {
                    if (ok && find(scheduleId) == null) {
                        onDeleted();
                    } else {
                        devices.post(Notice.brief("삭제하지 못했어요. 다시 시도해 주세요."));
                        finish(false);
                    }
                });
            }

            private void onDeleted() {
                if (schedules.getValue() == null) {
                    load();
                } else {
                    List<WeeklySchedule> left = new ArrayList<>(schedules.getValue());
                    left.removeIf(schedule -> schedule.scheduleId == scheduleId);
                    applyLocal(left);
                }
                devices.post(Notice.brief("예약을 삭제했어요."));
                finish(true);
            }

            private void finish(boolean done) {
                setPending(scheduleId, null);
                finishEdit(key, done);
            }
        });
    }

    private void startAdd(String key, WeeklyScheduleRequest request) {
        if (unconfirmed != null && !unconfirmed.key.equals(key)) unconfirmed = null;
        if (unconfirmed == null && schedules.getValue() != null) {
            sendAdd(key, request);
            return;
        }
        // 앞서 보낸 추가가 이미 만들어졌는데 또 보내면 같은 예약이 두 개가 된다. 목록부터 확인한다.
        load(ok -> {
            if (!ok) {
                failEdit(key, unconfirmed == null ? "저장하지 못했어요. 다시 시도해 주세요."
                        : "저장됐는지 확인하지 못했어요. 연결을 확인하고 다시 저장해 주세요.");
                return;
            }
            WeeklySchedule added = unconfirmed == null ? null
                    : WeeklyScheduleSave.findAdded(schedules.getValue(), unconfirmed.idsBefore, unconfirmed.request);
            unconfirmed = null;
            if (added == null) {
                sendAdd(key, request);
            } else if (WeeklyScheduleSave.matches(added, request)) {
                finishSave(key, request);
            } else {
                // 만들어진 뒤 사용자가 값을 바꿨다. 새로 만들지 않고 그 예약을 고친다.
                addedKey = key;
                addedId = added.scheduleId;
                updateFromEdit(key, added.scheduleId, request);
            }
        });
    }

    private void sendAdd(String key, WeeklyScheduleRequest request) {
        Set<Long> idsBefore = WeeklyScheduleSave.ids(schedules.getValue());
        RetrofitClient.getApi().addWeeklySchedule(request.toSingleSendBody()).enqueue(new Callback<WeeklySchedule>() {
            @Override
            public void onResponse(@NonNull Call<WeeklySchedule> call, @NonNull Response<WeeklySchedule> response) {
                if (response.isSuccessful()) {
                    replace(response.body());
                    finishSave(key, request);
                } else {
                    finishEdit(key, handleError("저장하지 못했어요. ", ApiError.from(response)));
                }
            }

            @Override
            public void onFailure(@NonNull Call<WeeklySchedule> call, @NonNull Throwable t) {
                unconfirmed = new UnconfirmedAdd(key, idsBefore, request);
                load(ok -> {
                    if (!ok) {
                        failEdit(key, "저장됐는지 확인하지 못했어요. 연결을 확인하고 다시 저장해 주세요.");
                        return;
                    }
                    unconfirmed = null;
                    if (WeeklyScheduleSave.findAdded(schedules.getValue(), idsBefore, request) != null) {
                        finishSave(key, request);
                    } else {
                        failEdit(key, "저장하지 못했어요. 다시 시도해 주세요.");
                    }
                });
            }
        });
    }

    private void updateFromEdit(String key, long scheduleId, WeeklyScheduleRequest request) {
        lockRow(scheduleId, request.enabled);
        sendUpdate(scheduleId, request, result -> {
            setPending(scheduleId, null);
            if (result == UpdateResult.DONE) {
                finishSave(key, request);
            } else {
                finishEdit(key, result == UpdateResult.GONE);
            }
        });
    }

    private enum UpdateResult { DONE, GONE, FAILED }

    /** 실패 안내까지 여기서 한다. */
    private void sendUpdate(long scheduleId, WeeklyScheduleRequest request, Consumer<UpdateResult> after) {
        RetrofitClient.getApi().updateWeeklySchedule(scheduleId, request).enqueue(new Callback<WeeklySchedule>() {
            @Override
            public void onResponse(@NonNull Call<WeeklySchedule> call, @NonNull Response<WeeklySchedule> response) {
                if (response.isSuccessful()) {
                    replace(response.body());
                    after.accept(UpdateResult.DONE);
                } else {
                    boolean gone = handleError("바꾸지 못했어요. ", ApiError.from(response));
                    after.accept(gone ? UpdateResult.GONE : UpdateResult.FAILED);
                }
            }

            @Override
            public void onFailure(@NonNull Call<WeeklySchedule> call, @NonNull Throwable t) {
                // 응답만 잃고 서버에는 반영됐을 수 있어 서버 값으로 판단한다.
                load(ok -> {
                    if (ok && WeeklyScheduleSave.matches(find(scheduleId), request)) {
                        after.accept(UpdateResult.DONE);
                    } else {
                        devices.post(Notice.brief("바꾸지 못했어요. 다시 시도해 주세요."));
                        after.accept(UpdateResult.FAILED);
                    }
                });
            }
        });
    }

    /** 실패를 알리고 목록을 맞춘다. 예약이 이미 없어 편집할 것이 없으면 true. */
    private boolean handleError(String prefix, ApiError error) {
        switch (WeeklyScheduleSave.outcome(error)) {
            case SCHEDULE_GONE:
                load(ok -> devices.post(Notice.brief("이미 삭제된 예약이에요." + (ok ? " 목록을 새로 고쳤어요." : ""))));
                return true;
            case DEVICE_GONE:
                devices.post(Notice.brief(ErrorMessages.describe(error)));
                devices.fetchDevices();
                load();
                return false;
            case LIMIT:
                load(ok -> devices.post(Notice.important(limitMessage())));
                return false;
            case UNAUTHORIZED:
                return false;
            default:
                devices.post(Notice.brief(prefix + ErrorMessages.describe(error)));
                return false;
        }
    }

    private boolean isSending() {
        EditState current = editState.getValue();
        return current != null && current.phase == EditState.Phase.SENDING;
    }

    private void finishSave(String key, WeeklyScheduleRequest request) {
        String next = WeeklyScheduleTime.nextText(request.command, request.time, request.days, Instant.now());
        devices.post(Notice.brief("예약을 저장했어요."
                + (!request.enabled ? " 목록에서 켜야 실행돼요." : next == null ? "" : " " + next)));
        finishEdit(key, true);
    }

    private void failEdit(String key, String message) {
        devices.post(Notice.brief(message));
        finishEdit(key, false);
    }

    private void finishEdit(String key, boolean close) {
        editState.setValue(new EditState(key, close ? EditState.Phase.DONE : EditState.Phase.FAILED));
    }

    /** 편집 화면을 나가 목록에서 같은 예약을 또 바꾸지 못하게 한다. fallback은 목록을 아직 못 받았을 때의 스위치 위치. */
    private void lockRow(long scheduleId, boolean fallback) {
        WeeklySchedule current = find(scheduleId);
        setPending(scheduleId, current != null ? current.enabled : fallback);
    }

    /** enabled가 null이면 기다림을 끝낸다. */
    private void setPending(long scheduleId, Boolean enabled) {
        Map<Long, Boolean> next = new HashMap<>(pending.getValue());
        if (enabled == null) {
            next.remove(scheduleId);
        } else {
            next.put(scheduleId, enabled);
        }
        pending.setValue(next);
    }

    private void replace(WeeklySchedule changed) {
        if (changed == null || changed.scheduleId == NEW || schedules.getValue() == null) {
            load();
            return;
        }
        List<WeeklySchedule> next = new ArrayList<>(schedules.getValue());
        next.removeIf(schedule -> schedule.scheduleId == changed.scheduleId);
        next.add(changed);
        applyLocal(next);
    }

    private void applyLocal(List<WeeklySchedule> next) {
        // 바꾸기 전에 보낸 조회가 늦게 도착해 옛 값으로 되돌리지 않게 한다.
        lastApplied = lastRequest;
        schedules.setValue(next);
    }
}
