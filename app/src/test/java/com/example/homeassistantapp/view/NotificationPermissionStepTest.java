package com.example.homeassistantapp.view;

import org.junit.Test;

import static com.example.homeassistantapp.view.NotificationPermissionStep.ASK;
import static com.example.homeassistantapp.view.NotificationPermissionStep.OPEN_SETTINGS;
import static com.example.homeassistantapp.view.NotificationPermissionStep.TURN_ON;
import static org.junit.Assert.assertEquals;

public class NotificationPermissionStepTest {
    private static final boolean[] BOOLS = {false, true};

    @Test
    public void canNotifyTrue_alwaysReturnsTurnOn() {
        for (boolean needsRuntime : BOOLS) {
            for (boolean askedBefore : BOOLS) {
                for (boolean showRationale : BOOLS) {
                    assertEquals(
                            TURN_ON,
                            NotificationPermissionStep.next(true, needsRuntime, askedBefore, showRationale));
                }
            }
        }
    }

    @Test
    public void cannotNotify_whenRuntimePermissionNotNeeded_alwaysOpensSettings() {
        for (boolean askedBefore : BOOLS) {
            for (boolean showRationale : BOOLS) {
                assertEquals(
                        OPEN_SETTINGS,
                        NotificationPermissionStep.next(false, false, askedBefore, showRationale));
            }
        }
    }

    @Test
    public void cannotNotify_needsRuntimePermissionAndNotAskedBefore_asks() {
        for (boolean showRationale : BOOLS) {
            assertEquals(
                    ASK,
                    NotificationPermissionStep.next(false, true, false, showRationale));
        }
    }

    @Test
    public void cannotNotify_needsRuntimePermissionAskedBeforeWithRationale_asks() {
        assertEquals(ASK, NotificationPermissionStep.next(false, true, true, true));
    }

    @Test
    public void cannotNotify_needsRuntimePermissionAskedBeforeWithoutRationale_opensSettings() {
        assertEquals(OPEN_SETTINGS, NotificationPermissionStep.next(false, true, true, false));
    }
}
