package com.example.homeassistantapp.view;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.example.homeassistantapp.dto.Device;

import org.junit.Test;

public class HomeTileTest {

    static Device device(String type, String state) {
        Device d = DeviceOrderTest.device("SN1");
        d.setName("거실 플러그");
        d.setType(type);
        d.setState(state);
        return d;
    }

    @Test
    public void matterOn_showsPowerAndTotal() {
        Device d = device("MATTER", "ON");
        d.setEnergy(12.44, 1.054);
        HomeTile tile = HomeTile.of(d);
        assertTrue(tile.showsPower);
        assertEquals("12.4 W", tile.powerText);
        assertEquals("누적 1.05 kWh", tile.metaText);
        assertTrue(tile.switchChecked);
        assertTrue(tile.switchEnabled);
        assertEquals("켜짐", tile.chipText);
    }

    @Test
    public void matterWithoutEnergyYet_showsDash() {
        HomeTile tile = HomeTile.of(device("MATTER", "ON"));
        assertEquals("–", tile.powerText);
        assertEquals("누적 –", tile.metaText);
    }

    @Test
    public void matterOff_hidesStalePowerButKeepsTotal() {
        Device d = device("MATTER", "OFF");
        d.setEnergy(9.8, 0.32);
        HomeTile tile = HomeTile.of(d);
        assertEquals("–", tile.powerText);
        assertEquals("누적 0.32 kWh", tile.metaText);
        assertFalse(tile.switchChecked);
        assertTrue(tile.switchEnabled);
    }

    @Test
    public void offline_locksSwitchAndGivesReason() {
        HomeTile tile = HomeTile.of(device("TCP_DIY", "OFFLINE"));
        assertFalse(tile.switchEnabled);
        assertEquals("기기 응답 없음", tile.metaText);
        assertEquals(DeviceStateLabel.Tone.OFFLINE, tile.tone);
    }

    @Test
    public void tcpDiy_hasNoPowerLine() {
        HomeTile tile = HomeTile.of(device("TCP_DIY", "ON"));
        assertFalse(tile.showsPower);
        assertEquals("", tile.metaText);
        assertTrue(tile.opensDetail);
    }

    @Test
    public void pairingItem_hasNoSwitchAndDoesNotOpen() {
        Device d = DeviceOrderTest.pairing();
        d.setType("MATTER");
        HomeTile tile = HomeTile.of(d);
        assertTrue(tile.pairing);
        assertFalse(tile.switchVisible);
        assertFalse(tile.opensDetail);
        assertEquals("등록 중…", tile.chipText);
    }

    @Test
    public void turningOn_keepsRequestedPositionAndLocks() {
        Device d = device("MATTER", "LOADING");
        d.setPendingCommand("ON");
        HomeTile tile = HomeTile.of(d);
        assertTrue(tile.switchChecked);
        assertFalse(tile.switchEnabled);
        assertEquals("켜는 중…", tile.chipText);
        assertEquals(DeviceStateLabel.Tone.WARNING, tile.tone);
        assertFalse(tile.showsRefresh);
    }

    @Test
    public void turningOff_showsTurningOff() {
        Device d = device("TCP_DIY", "LOADING");
        d.setPendingCommand("OFF");
        HomeTile tile = HomeTile.of(d);
        assertFalse(tile.switchChecked);
        assertFalse(tile.switchEnabled);
        assertEquals("끄는 중…", tile.chipText);
    }

    @Test
    public void unknown_showsRefreshButton() {
        HomeTile tile = HomeTile.of(device("MATTER", "UNKNOWN"));
        assertTrue(tile.showsRefresh);
        assertFalse(tile.switchEnabled);
        assertEquals("알 수 없음", tile.chipText);
    }

    @Test
    public void loadingAndKnownStates_haveNoRefreshButton() {
        assertFalse(HomeTile.of(device("MATTER", "LOADING")).showsRefresh);
        assertFalse(HomeTile.of(device("MATTER", "ON")).showsRefresh);
        assertFalse(HomeTile.of(device("MATTER", "OFF")).showsRefresh);
    }

    @Test
    public void emptyHome_onlyWhenListArrivedEmpty() {
        assertTrue(HomeTile.isEmptyHome(new java.util.ArrayList<>()));
        assertFalse(HomeTile.isEmptyHome(null));
        assertFalse(HomeTile.isEmptyHome(java.util.Collections.singletonList(DeviceOrderTest.pairing())));
    }

    @Test
    public void config_hidesPowerAndTotal() {
        Device d = device("MATTER", "ON");
        d.setEnergy(12.44, 1.054);
        HomeTile tile = HomeTile.of(d, new TileConfig(false, false, false, 1));
        assertFalse(tile.showsPower);
        assertEquals("", tile.metaText);
    }

    @Test
    public void config_offlineMessageStaysEvenIfTotalOff() {
        HomeTile tile = HomeTile.of(device("MATTER", "OFFLINE"), new TileConfig(true, false, false, 1));
        assertEquals("기기 응답 없음", tile.metaText);
    }

    @Test
    public void config_spanAndTrend() {
        HomeTile tile = HomeTile.of(device("MATTER", "ON"), new TileConfig(true, true, true, 2));
        assertEquals(2, tile.span);
        assertTrue(tile.showsTrend);
        assertEquals(1, HomeTile.of(device("MATTER", "ON")).span);
        assertFalse(HomeTile.of(device("MATTER", "ON")).showsTrend);
    }

    @Test
    public void config_tcpDiyKeepsOnlySpan() {
        HomeTile tile = HomeTile.of(device("TCP_DIY", "ON"), new TileConfig(true, true, true, 2));
        assertEquals(2, tile.span);
        assertFalse(tile.showsTrend);
        assertFalse(tile.showsPower);
    }

    @Test
    public void config_pairingIsAlwaysOneCell() {
        HomeTile tile = HomeTile.of(DeviceOrderTest.pairing(), new TileConfig(true, true, true, 2));
        assertEquals(1, tile.span);
        assertFalse(tile.showsTrend);
    }

    @Test
    public void config_nullMeansDefault() {
        Device d = device("MATTER", "ON");
        assertEquals(HomeTile.of(d).metaText, HomeTile.of(d, null).metaText);
    }

    @Test
    public void scheduledOff_countsDownWithSwitchAtTarget() {
        Device d = device("TCP_DIY", "ON");
        d.setScheduled("OFF", 45_000L);
        HomeTile tile = HomeTile.of(d, null, 7_000L);
        assertEquals("약 38초 뒤 꺼짐", tile.chipText);
        assertEquals("꺼짐 예약, 약 40초 남음", tile.chipDescription);
        assertEquals(DeviceStateLabel.Tone.WARNING, tile.tone);
        assertFalse(tile.switchChecked);
        // 반대로 누르면 ON을 보내 예약을 취소한다.
        assertTrue(tile.switchEnabled);
    }

    @Test
    public void scheduledPastDue_waitsForCheck() {
        Device d = device("TCP_DIY", "ON");
        d.setScheduled("OFF", 45_000L);
        assertEquals("꺼지는 중…", HomeTile.of(d, null, 46_000L).chipText);
    }

    @Test
    public void scheduledOn_showsTurningOn() {
        Device d = device("TCP_DIY", "OFF");
        d.setScheduled("ON", 10_000L);
        HomeTile tile = HomeTile.of(d, null, 0L);
        assertEquals("약 10초 뒤 켜짐", tile.chipText);
        assertTrue(tile.switchChecked);
    }

    @Test
    public void requestInFlightWinsOverSchedule() {
        Device d = device("TCP_DIY", "LOADING");
        d.setScheduled("OFF", 45_000L);
        d.setPendingCommand("ON");
        HomeTile tile = HomeTile.of(d, null, 0L);
        assertEquals("켜는 중…", tile.chipText);
        assertFalse(tile.switchEnabled);
    }

    @Test
    public void offlineOrCheckingHidesSchedule() {
        Device d = device("TCP_DIY", "OFFLINE");
        d.setScheduled("OFF", 45_000L);
        assertEquals("오프라인", HomeTile.of(d, null, 0L).chipText);
        d.setState("LOADING");
        assertEquals("확인 중…", HomeTile.of(d, null, 0L).chipText);
    }

    @Test
    public void noSchedule_descriptionIsChipText() {
        HomeTile tile = HomeTile.of(device("MATTER", "ON"));
        assertEquals(tile.chipText, tile.chipDescription);
    }

    @Test
    public void offlineAndUnknown_showHintAndRefresh() {
        HomeTile offline = HomeTile.of(device("MATTER", "OFFLINE"));
        assertTrue(offline.showsRefresh);
        assertEquals("기기가 응답하지 않아요. 전원과 Wi-Fi를 확인한 뒤 새로고침해 주세요.", offline.hintText);
        HomeTile unknown = HomeTile.of(device("TCP_DIY", "UNKNOWN"));
        assertTrue(unknown.showsRefresh);
        assertEquals("상태를 확인하지 못했어요. 새로고침을 눌러 다시 확인해 주세요.", unknown.hintText);
    }

    @Test
    public void normalStates_haveNoHint() {
        for (String state : new String[]{"ON", "OFF", "LOADING"}) {
            assertNull(state, HomeTile.of(device("MATTER", state)).hintText);
        }
        Device turning = device("MATTER", "OFFLINE");
        turning.setPendingCommand("ON");
        assertNull(HomeTile.of(turning).hintText);
        assertFalse(HomeTile.of(turning).showsRefresh);
    }
}
