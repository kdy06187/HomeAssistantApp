package com.example.homeassistantapp.view;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.example.homeassistantapp.dto.Device;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

public class ScheduleLabelTest {
    @Test
    public void secondsLeftRoundsUpAndStopsAtZero() {
        assertEquals(45, ScheduleLabel.secondsLeft(45_000L, 0L));
        assertEquals(1, ScheduleLabel.secondsLeft(200L, 0L));
        assertEquals(0, ScheduleLabel.secondsLeft(0L, 0L));
        assertEquals(0, ScheduleLabel.secondsLeft(0L, 5_000L));
    }

    @Test
    public void descriptionChangesOnlyEveryTenSeconds() {
        assertEquals("꺼짐 예약, 약 40초 남음", ScheduleLabel.description("OFF", 38_000L, 0L));
        assertEquals("꺼짐 예약, 약 40초 남음", ScheduleLabel.description("OFF", 31_000L, 0L));
        assertEquals("꺼짐 예약, 약 30초 남음", ScheduleLabel.description("OFF", 30_000L, 0L));
        assertEquals("켜지는 중", ScheduleLabel.description("ON", 0L, 1L));
    }

    @Test
    public void anyScheduled() {
        Device plain = new Device();
        Device scheduled = new Device();
        scheduled.setScheduled("OFF", 1L);
        assertFalse(ScheduleLabel.anyScheduled(null));
        assertFalse(ScheduleLabel.anyScheduled(Collections.singletonList(plain)));
        assertTrue(ScheduleLabel.anyScheduled(Arrays.asList(null, plain, scheduled)));
    }
}
