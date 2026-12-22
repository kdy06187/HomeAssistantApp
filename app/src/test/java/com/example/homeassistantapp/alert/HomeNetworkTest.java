package com.example.homeassistantapp.alert;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class HomeNetworkTest {

    @Test
    public void prefix24_insideAndOutside() {
        assertTrue(HomeNetwork.contains("192.168.219.10", 24, "192.168.219.105"));
        assertTrue(HomeNetwork.contains("192.168.219.10", 24, "192.168.219.254"));
        assertFalse(HomeNetwork.contains("192.168.219.10", 24, "192.168.218.105"));
        assertFalse(HomeNetwork.contains("192.168.219.10", 24, "192.168.220.10"));
    }

    @Test
    public void prefix16_insideAndOutside() {
        assertTrue(HomeNetwork.contains("10.10.1.5", 16, "10.10.200.99"));
        assertTrue(HomeNetwork.contains("10.10.1.5", 16, "10.10.0.1"));
        assertFalse(HomeNetwork.contains("10.10.1.5", 16, "10.11.1.5"));
        assertFalse(HomeNetwork.contains("10.10.1.5", 16, "10.9.255.254"));
    }

    @Test
    public void prefix23_insideAndOutside() {
        assertTrue(HomeNetwork.contains("192.168.2.50", 23, "192.168.2.1"));
        assertTrue(HomeNetwork.contains("192.168.2.50", 23, "192.168.3.200"));
        assertFalse(HomeNetwork.contains("192.168.2.50", 23, "192.168.1.255"));
        assertFalse(HomeNetwork.contains("192.168.2.50", 23, "192.168.4.1"));
    }

    @Test
    public void differentPrivateRanges_returnsFalse() {
        assertFalse(HomeNetwork.contains("10.0.0.5", 24, "192.168.0.5"));
        assertFalse(HomeNetwork.contains("172.16.0.5", 16, "192.168.0.5"));
        assertFalse(HomeNetwork.contains("192.168.1.5", 8, "10.168.1.5"));
    }

    @Test
    public void invalidPrefixLength_returnsFalse() {
        assertFalse(HomeNetwork.contains("192.168.1.10", 0, "192.168.1.10"));
        assertFalse(HomeNetwork.contains("192.168.1.10", 33, "192.168.1.10"));
        assertFalse(HomeNetwork.contains("192.168.1.10", -1, "192.168.1.10"));
    }

    @Test
    public void nullOrInvalidPhoneAddress_returnsFalse() {
        assertFalse(HomeNetwork.contains(null, 24, "192.168.1.10"));
        assertFalse(HomeNetwork.contains("", 24, "192.168.1.10"));
        assertFalse(HomeNetwork.contains("not-an-ip", 24, "192.168.1.10"));
        assertFalse(HomeNetwork.contains("192.168.1.256", 24, "192.168.1.10"));
        assertFalse(HomeNetwork.contains("192.168.1", 24, "192.168.1.10"));
    }

    @Test
    public void publicOrLocalhostServer_returnsFalse() {
        assertFalse(HomeNetwork.contains("8.8.8.1", 24, "8.8.8.8"));
        assertFalse(HomeNetwork.contains("1.1.1.2", 24, "1.1.1.1"));
        assertFalse(HomeNetwork.contains("127.0.0.1", 24, "127.0.0.1"));
        assertFalse(HomeNetwork.contains("127.0.0.2", 8, "127.0.0.1"));
        assertFalse(HomeNetwork.contains("192.168.1.10", 24, null));
    }
}
