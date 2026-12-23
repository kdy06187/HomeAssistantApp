package com.example.homeassistantapp.alert;

import com.example.homeassistantapp.network.CommissionInputValidator;

/** 폰이 서버와 같은 내부망에 있는지 주소만으로 판단한다. */
public final class HomeNetwork {
    private HomeNetwork() {}

    /** 폰 주소의 앞 prefixLength 비트가 서버 주소와 같으면 true. */
    public static boolean contains(String phoneIpv4, int prefixLength, String serverIp) {
        if (!CommissionInputValidator.isLanIpv4(serverIp)) return false;
        if (phoneIpv4 == null || !CommissionInputValidator.isIpv4(phoneIpv4)) return false;
        if (prefixLength < 1 || prefixLength > 32) return false;

        int mask = -1 << (32 - prefixLength);
        return (toBits(phoneIpv4) & mask) == (toBits(serverIp) & mask);
    }

    private static int toBits(String ipv4) {
        int bits = 0;
        for (String part : ipv4.split("\\.")) {
            bits = (bits << 8) | Integer.parseInt(part);
        }
        return bits;
    }
}
