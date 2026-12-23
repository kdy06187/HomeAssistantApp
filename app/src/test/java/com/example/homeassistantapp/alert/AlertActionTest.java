package com.example.homeassistantapp.alert;

import com.example.homeassistantapp.alert.AlertAction.Kind;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class AlertActionTest {
    private static final String DEVICE_TEXT = "30분 넘게 응답이 없어요. 전원과 Wi-Fi를 확인해 주세요.";

    @Test
    public void notifyDevice_withName_usesQuotedDeviceName() {
        AlertAction action = AlertAction.notifyDevice("d1", "거실 스위치");

        assertEquals(Kind.NOTIFY_DEVICE, action.kind);
        assertEquals("d1", action.deviceId);
        assertEquals("거실 스위치", action.deviceName);
        assertEquals("‘거실 스위치’가 오프라인이에요", action.title());
        assertEquals(DEVICE_TEXT, action.text());
    }

    @Test
    public void notifyDevice_withoutNameOrBlank_usesGenericDeviceTitle() {
        for (String name : new String[]{null, "", "   ", "\t\n"}) {
            AlertAction action = AlertAction.notifyDevice("d1", name);

            assertEquals(Kind.NOTIFY_DEVICE, action.kind);
            assertEquals("기기가 오프라인이에요", action.title());
            assertEquals(DEVICE_TEXT, action.text());
        }
    }

    @Test
    public void notifyServer_usesServerMessages() {
        AlertAction action = AlertAction.notifyServer();

        assertEquals(Kind.NOTIFY_SERVER, action.kind);
        assertNull(action.deviceId);
        assertNull(action.deviceName);
        assertEquals("홈 서버에 연결할 수 없어요", action.title());
        assertEquals("서버가 켜져 있는지 확인해 주세요. 다른 곳의 Wi-Fi라면 무시해도 돼요.", action.text());
    }

    @Test
    public void clearActions_returnNullTitleAndText() {
        AlertAction clearDevice = AlertAction.clearDevice("d1");
        assertEquals(Kind.CLEAR_DEVICE, clearDevice.kind);
        assertEquals("d1", clearDevice.deviceId);
        assertNull(clearDevice.deviceName);
        assertNull(clearDevice.title());
        assertNull(clearDevice.text());

        AlertAction clearServer = AlertAction.clearServer();
        assertEquals(Kind.CLEAR_SERVER, clearServer.kind);
        assertNull(clearServer.deviceId);
        assertNull(clearServer.deviceName);
        assertNull(clearServer.title());
        assertNull(clearServer.text());
    }
}
