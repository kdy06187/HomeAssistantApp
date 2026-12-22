package com.example.homeassistantapp.dto;

import com.google.gson.annotations.SerializedName;

public class ControlRequest {
    @SerializedName("deviceId")
    public String deviceId;
    @SerializedName("command")
    public String command;
    // boolean이면 false도 JSON에 실린다. null이면 Gson이 키를 뺀다.
    @SerializedName("force")
    public Boolean force;

    public ControlRequest(String deviceId,String command) {
        this.deviceId = deviceId;
        this.command = command;
    }

    public static ControlRequest forceOff(String deviceId) {
        ControlRequest request = new ControlRequest(deviceId, "OFF");
        request.force = Boolean.TRUE;
        return request;
    }
}
