package com.example.homeassistantapp.view;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.example.homeassistantapp.network.ConnectionState;

import org.junit.Test;

public class ListFailureTextTest {
    @Test
    public void tokenErrorPointsToSettings() {
        ListFailureText t = ListFailureText.of(ConnectionState.Kind.TOKEN_ERROR);
        assertEquals(ListFailureText.Action.OPEN_SETTINGS, t.action);
        assertEquals("설정으로", t.buttonLabel);
        assertTrue(t.body.contains("토큰"));
    }

    @Test
    public void unreachableOrUnknownRetries() {
        for (ConnectionState.Kind kind : new ConnectionState.Kind[]{ConnectionState.Kind.UNREACHABLE, ConnectionState.Kind.OK, null}) {
            ListFailureText t = ListFailureText.of(kind);
            assertEquals(ListFailureText.Action.RETRY, t.action);
            assertEquals("다시 시도", t.buttonLabel);
            assertTrue(t.body.contains("Wi-Fi"));
        }
    }
}
