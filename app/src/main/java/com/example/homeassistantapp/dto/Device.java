package com.example.homeassistantapp.dto;

import com.google.gson.annotations.SerializedName;

public class Device {
    @SerializedName("deviceId")
    public String id;
    @SerializedName("name")
    public String name;
    @SerializedName("protocolType")
    public String type;
    // TCP_DIY는 마지막 접속 IP, Matter는 null
    @SerializedName("ip")
    public String ip;
    @SerializedName("state")
    public String state;
    // 서버가 끊김을 알아챈 시각(ISO 8601 UTC). OFFLINE이 아니면 null
    @SerializedName("offlineSince")
    public String offlineSince;

    public boolean isPairing;

    // 화면용 값. 서버 목록에는 없고 E6 응답으로 채운다(transient: JSON에서 빠짐).
    private transient Double activePowerW;
    private transient Double totalEnergyKwh;

    public Double getActivePowerW() {
        return activePowerW;
    }

    public Double getTotalEnergyKwh() {
        return totalEnergyKwh;
    }

    // 보낸 제어 명령("ON"/"OFF"). 응답이 올 때까지 스위치를 이 값에 두고 잠근다.
    private transient String pendingCommand;

    public String getPendingCommand() {
        return pendingCommand;
    }

    public void setPendingCommand(String pendingCommand) {
        this.pendingCommand = pendingCommand;
    }

    // 서버가 202로 받아 두고 나중에 실행할 명령과 그 예정 시각(부팅 뒤 경과 ms). 없으면 null.
    private transient String scheduledCommand;
    private transient long scheduledDueAtMs;

    public String getScheduledCommand() {
        return scheduledCommand;
    }

    public long getScheduledDueAtMs() {
        return scheduledDueAtMs;
    }

    public void setScheduled(String command, long dueAtMs) {
        this.scheduledCommand = command;
        this.scheduledDueAtMs = dueAtMs;
    }

    public void clearScheduled() {
        setScheduled(null, 0L);
    }

    public void setEnergy(Double activePowerW, Double totalEnergyKwh) {
        this.activePowerW = activePowerW;
        this.totalEnergyKwh = totalEnergyKwh;
    }

    public boolean isPairing() {
        return isPairing;
    }

    public void setPairing(boolean pairing) {
        isPairing = pairing;
    }

    public void setId(String id) {
        this.id = id;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getType() {
        return type;
    }
    public void setState(String state) {
        this.state = state;
    }

    public String getState() {
        return state;
    }
}
