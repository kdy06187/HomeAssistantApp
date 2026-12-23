package com.example.homeassistantapp.dto;

import com.google.gson.Gson;
import com.google.gson.annotations.SerializedName;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import okio.BufferedSink;

/** 예약 추가·수정 본문. 수정은 전체 교체라 바꾸지 않는 값도 모두 보낸다. */
public class WeeklyScheduleRequest {
    @SerializedName("deviceId")
    public final String deviceId;
    @SerializedName("command")
    public final String command;
    @SerializedName("time")
    public final String time;
    @SerializedName("days")
    public final List<String> days;
    @SerializedName("enabled")
    public final boolean enabled;

    public WeeklyScheduleRequest(String deviceId, String command, String time, List<String> days, boolean enabled) {
        this.deviceId = deviceId;
        this.command = command;
        this.time = time;
        this.days = days;
        this.enabled = enabled;
    }

    /** 켜고 끄기만 바꾼 요청. */
    public static WeeklyScheduleRequest withEnabled(WeeklySchedule schedule, boolean enabled) {
        return new WeeklyScheduleRequest(schedule.deviceId, schedule.command, schedule.time, schedule.days, enabled);
    }

    /** 추가용 본문. 연결이 끊기면 OkHttp가 요청을 몰래 다시 보내 같은 예약이 여러 개 생기므로, 한 번만 보내게 한다. */
    public RequestBody toSingleSendBody() {
        byte[] json = new Gson().toJson(this).getBytes(StandardCharsets.UTF_8);
        return new RequestBody() {
            @Override
            public MediaType contentType() {
                return MediaType.get("application/json; charset=UTF-8");
            }

            @Override
            public long contentLength() {
                return json.length;
            }

            @Override
            public boolean isOneShot() {
                return true;
            }

            @Override
            public void writeTo(BufferedSink sink) throws IOException {
                sink.write(json);
            }
        };
    }
}
