package com.example.homeassistantapp.view.detail;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.view.ContextThemeWrapper;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.FrameLayout;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.example.homeassistantapp.R;
import com.example.homeassistantapp.dto.Device;
import com.example.homeassistantapp.view.HomeTile;
import com.google.android.material.materialswitch.MaterialSwitch;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

@RunWith(AndroidJUnit4.class)
public class StatusCardTest {
    private final List<Boolean> sent = new ArrayList<>();
    private final Device device = new Device();
    private StatusCard card;
    private MaterialSwitch toggle;

    @Before
    public void setUp() {
        device.setId("PC_1");
        device.setName("작업 컴퓨터");
        device.setType("MATTER");
        onMain(() -> {
            ContextThemeWrapper context = new ContextThemeWrapper(
                    InstrumentationRegistry.getInstrumentation().getTargetContext(), R.style.Theme_HomeAssistantApp);
            View root = LayoutInflater.from(context).inflate(R.layout.detail_status_card, new FrameLayout(context), true);
            toggle = root.findViewById(R.id.switchDetail);
            card = new StatusCard(root, new StatusCard.Listener() {
                @Override
                public void onToggle(boolean turnOn) {
                    sent.add(turnOn);
                }

                @Override
                public void onRefresh() {}
            });
        });
    }

    @Test
    public void rejectedOff_whileStillPressed_doesNotSendOn() {
        onMain(() -> {
            show("ON", null);
            tapKeepingPressed();
            show("LOADING", "OFF");
            assertTrue("눌림 표시가 남은 채여야 재현된다", toggle.isPressed());
            show("ON", null);
            assertTrue(toggle.isChecked());
        });
        assertEquals(Collections.singletonList(false), sent);
    }

    @Test
    public void userTaps_stillSendAfterUpdates() {
        onMain(() -> {
            show("ON", null);
            tapKeepingPressed();
            show("OFF", null);
            tapKeepingPressed();
        });
        assertEquals(Arrays.asList(false, true), sent);
    }

    @Test
    public void tapDuringScheduledOff_sendsOnToCancel() {
        onMain(() -> {
            device.setScheduled("OFF", Long.MAX_VALUE);
            show("ON", null);
            tapKeepingPressed();
        });
        assertEquals(Collections.singletonList(true), sent);
    }

    private void show(String state, String pendingCommand) {
        device.setState(state);
        device.setPendingCommand(pendingCommand);
        card.bind(HomeTile.of(device));
    }

    /** 짧게 누르면 눌림 표시는 클릭이 처리된 뒤에도 잠깐 남는다. */
    private void tapKeepingPressed() {
        toggle.setPressed(true);
        toggle.performClick();
    }

    private static void onMain(Runnable action) {
        InstrumentationRegistry.getInstrumentation().runOnMainSync(action);
    }
}
