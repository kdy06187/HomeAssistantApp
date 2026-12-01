package com.example.homeassistantapp.viewmodel;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.example.homeassistantapp.dto.Device;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class ScheduledCommandsTest {
    private static Device device(String id) {
        Device d = new Device();
        d.setId(id);
        d.setState("ON");
        return d;
    }

    @Test
    public void putUsesDelayFromServer() {
        ScheduledCommands s = new ScheduledCommands();
        ScheduledCommands.Entry e = s.put("PC", "OFF", 45, 1_000L);
        assertEquals("OFF", e.command);
        assertEquals(46_000L, e.dueAtMs);
        assertEquals(e, s.get("PC"));
    }

    @Test
    public void missingOrNegativeDelayAssumesLongestKnown() {
        ScheduledCommands s = new ScheduledCommands();
        assertEquals(45_000L, s.put("A", "OFF", null, 0L).dueAtMs);
        assertEquals(45_000L, s.put("B", "OFF", -1, 0L).dueAtMs);
    }

    @Test
    public void clearAndEmpty() {
        ScheduledCommands s = new ScheduledCommands();
        s.put("PC", "OFF", 10, 0L);
        assertFalse(s.isEmpty());
        s.clear("PC");
        assertNull(s.get("PC"));
        assertTrue(s.isEmpty());
    }

    @Test
    public void carryOverMarksFreshDevicesAndDropsVanished() {
        ScheduledCommands s = new ScheduledCommands();
        s.put("PC", "OFF", 45, 0L);
        s.put("GONE", "OFF", 45, 0L);
        Device pc = device("PC");
        Device other = device("LAMP");
        s.carryOver(Arrays.asList(pc, other));
        assertEquals("OFF", pc.getScheduledCommand());
        assertEquals(45_000L, pc.getScheduledDueAtMs());
        assertNull(other.getScheduledCommand());
        assertNull(s.get("GONE"));
    }

    @Test
    public void carryOverSkipsPairingItemAndNull() {
        ScheduledCommands s = new ScheduledCommands();
        s.put("PC", "OFF", 45, 0L);
        Device pairing = device("TEMP_PAIRING");
        pairing.setPairing(true);
        s.put("TEMP_PAIRING", "OFF", 45, 0L);
        List<Device> list = new ArrayList<>(Arrays.asList(pairing, null, device("PC")));
        s.carryOver(list);
        assertNull(list.get(0).getScheduledCommand());
        s.carryOver(null);
        assertEquals("OFF", s.get("PC").command);
    }

    @Test
    public void missedOnlyWhenOpposite() {
        assertTrue(ScheduledCommands.missed("OFF", "ON"));
        assertTrue(ScheduledCommands.missed("ON", "OFF"));
        assertFalse(ScheduledCommands.missed("OFF", "OFF"));
        assertFalse(ScheduledCommands.missed("OFF", "OFFLINE"));
        assertFalse(ScheduledCommands.missed("OFF", null));
    }

    @Test
    public void missedMessage() {
        assertEquals("‘PC’이(가) 아직 켜져 있어요. 예약이 취소됐을 수 있어요.", ScheduledCommands.missedMessage("PC", "OFF"));
        assertEquals("‘작업 컴퓨터’가 아직 켜져 있어요. 예약이 취소됐을 수 있어요.", ScheduledCommands.missedMessage("작업 컴퓨터", "OFF"));
        assertEquals("‘거실 전등’이 아직 꺼져 있어요. 예약이 취소됐을 수 있어요.", ScheduledCommands.missedMessage("거실 전등", "ON"));
        assertEquals("기기가 아직 켜져 있어요. 예약이 취소됐을 수 있어요.", ScheduledCommands.missedMessage(null, "OFF"));
    }

    @Test
    public void secondsLeftRoundsUpAndStopsAtZero() {
        assertEquals(45, ScheduledCommands.secondsLeft(45_000L, 0L));
        assertEquals(1, ScheduledCommands.secondsLeft(200L, 0L));
        assertEquals(0, ScheduledCommands.secondsLeft(0L, 0L));
        assertEquals(0, ScheduledCommands.secondsLeft(0L, 5_000L));
    }
}
