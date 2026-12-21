package com.cscodetech.freshfastfooddeliveryboy.retrofit;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import okhttp3.Dns;

/**
 * DNS with fallback for delivery-test1.switchs.co.
 * Some Android/emulator resolvers return NXDOMAIN even when the host is reachable;
 * fallback keeps TLS SNI hostname while connecting to the known A record.
 */
public final class ApiDns implements Dns {

    public static final String API_HOST = "delivery-test1.switchs.co";
    /** Current A record for API_HOST (Cloudflare/origin). */
    public static final String API_FALLBACK_IPV4 = "148.113.168.53";

    private final Dns systemDns;

    public ApiDns() {
        this(Dns.SYSTEM);
    }

    public ApiDns(Dns systemDns) {
        this.systemDns = systemDns != null ? systemDns : Dns.SYSTEM;
    }

    @Override
    public List<InetAddress> lookup(String hostname) throws UnknownHostException {
        if (hostname == null || hostname.isEmpty()) {
            throw new UnknownHostException("empty hostname");
        }

        try {
            List<InetAddress> resolved = systemDns.lookup(hostname);
            if (resolved != null && !resolved.isEmpty()) {
                return resolved;
            }
        } catch (UnknownHostException ignored) {
            // try fallback below
        }

        if (API_HOST.equalsIgnoreCase(hostname)) {
            return Collections.singletonList(fallbackAddress());
        }

        throw new UnknownHostException(hostname);
    }

    static InetAddress fallbackAddress() throws UnknownHostException {
        // Bind hostname to IP so TLS SNI / Host header stay correct.
        byte[] ip = new byte[]{
                (byte) 148,
                (byte) 113,
                (byte) 168,
                (byte) 53
        };
        return InetAddress.getByAddress(API_HOST, ip);
    }

    public static boolean isFallbackIp(String ip) {
        return API_FALLBACK_IPV4.equals(ip);
    }

    public static List<String> expectedHosts() {
        return Arrays.asList(API_HOST);
    }
}
