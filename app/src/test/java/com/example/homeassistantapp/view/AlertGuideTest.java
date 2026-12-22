package com.example.homeassistantapp.view;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class AlertGuideTest {
    @Test
    public void switchOff_showsNothing() {
        for (boolean canNotify : new boolean[]{true, false}) {
            for (boolean unrestricted : new boolean[]{true, false}) {
                assertEquals(AlertGuide.NONE, AlertGuide.of(false, canNotify, unrestricted));
            }
        }
    }

    @Test
    public void blockedNotification_isShownBeforeBattery() {
        assertEquals(AlertGuide.PERMISSION, AlertGuide.of(true, false, false));
        assertEquals(AlertGuide.PERMISSION, AlertGuide.of(true, false, true));
    }

    @Test
    public void restrictedBattery_isShownOnlyWhileRestricted() {
        assertEquals(AlertGuide.BATTERY, AlertGuide.of(true, true, false));
        assertEquals(AlertGuide.NONE, AlertGuide.of(true, true, true));
    }
}
