package com.example.homeassistantapp.api;

import android.service.controls.Control;

import com.example.homeassistantapp.dto.AddDeviceRequest;
import com.example.homeassistantapp.dto.CommissionJobResponse;
import com.example.homeassistantapp.dto.ControlRequest;
import com.example.homeassistantapp.dto.ControlResponse;
import com.example.homeassistantapp.dto.DeleteDeviceRequest;
import com.example.homeassistantapp.dto.DeleteDeviceResponse;
import com.example.homeassistantapp.dto.DeleteWeeklyScheduleResponse;
import com.example.homeassistantapp.dto.DeviceListResponse;
import com.example.homeassistantapp.dto.DeviceStateResponse;
import com.example.homeassistantapp.dto.EnergyLog;
import com.example.homeassistantapp.dto.EnergyLogResponse;
import com.example.homeassistantapp.dto.EnergyResponse;
import com.example.homeassistantapp.dto.WeeklySchedule;
import com.example.homeassistantapp.dto.WeeklyScheduleListResponse;
import com.example.homeassistantapp.dto.WeeklyScheduleRequest;


import java.util.List;

import okhttp3.RequestBody;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface HomeAssistantApi {
    @GET("/api/devices")
    Call<DeviceListResponse> getDeviceList();
    /** 본문을 해석하지 않고 받는다. 통신 실패와 읽을 수 없는 본문을 구분해야 할 때 쓴다. */
    @GET("/api/devices")
    Call<ResponseBody> getDeviceListRaw();
    @POST("/api/control")
    Call<ControlResponse> controlDevice(@Body ControlRequest request);
    @POST("/api/commission")
    Call<CommissionJobResponse> addDevice(@Body AddDeviceRequest request);

    @GET("/api/commission/{jobId}")
    Call<CommissionJobResponse> getCommissionJob(@Path("jobId") String jobId);
    @POST("/api/devices/delete")
    Call<DeleteDeviceResponse> deleteDevice(@Body DeleteDeviceRequest request);
    @GET("/api/devices/{deviceId}/state")
    Call<DeviceStateResponse> getDeviceState(@Path("deviceId") String deviceId
            , @Query("isManualRefresh") boolean isManualRefresh);
    @GET("/api/devices/{deviceId}/energy")
    Call<EnergyResponse> getDeviceEnergy(@Path("deviceId") String deviceId);
    @GET("/api/devices/{id}/energy/history")
    Call<EnergyLogResponse> getDeviceEnergyHistory(@Path("id") String deviceId);
    /** 집계 모드. from·to는 +09:00 날짜 "YYYY-MM-DD", period는 day/week/month. */
    @GET("/api/devices/{id}/energy/history")
    Call<EnergyLogResponse> getDeviceEnergySummary(@Path("id") String deviceId, @Query("from") String from,
                                                   @Query("to") String to, @Query("period") String period);

    /** 모든 기기의 예약. */
    @GET("/api/schedules")
    Call<WeeklyScheduleListResponse> getWeeklySchedules();
    /** 본문은 WeeklyScheduleRequest.toSingleSendBody()로 만든다. */
    @POST("/api/schedules")
    Call<WeeklySchedule> addWeeklySchedule(@Body RequestBody request);
    /** 전체 교체. 켜고 끄기도 이 요청으로 한다. */
    @PUT("/api/schedules/{scheduleId}")
    Call<WeeklySchedule> updateWeeklySchedule(@Path("scheduleId") long scheduleId, @Body WeeklyScheduleRequest request);
    @DELETE("/api/schedules/{scheduleId}")
    Call<DeleteWeeklyScheduleResponse> deleteWeeklySchedule(@Path("scheduleId") long scheduleId);
}
