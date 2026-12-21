package com.cscodetech.freshfastfooddeliveryboy.retrofit;

import org.junit.Test;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.Collections;
import java.util.List;

import okhttp3.Dns;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class ApiDnsTest {

    @Test
    public void lookup_usesSystemResult_whenAvailable() throws Exception {
        Dns fakeSystem = hostname -> Collections.singletonList(
                InetAddress.getByName("127.0.0.1")
        );
        ApiDns dns = new ApiDns(fakeSystem);

        List<InetAddress> result = dns.lookup(ApiDns.API_HOST);
        assertEquals(1, result.size());
        assertEquals("127.0.0.1", result.get(0).getHostAddress());
    }

    @Test
    public void lookup_fallsBackToKnownIp_whenSystemFails() throws Exception {
        Dns failing = hostname -> {
            throw new UnknownHostException(hostname);
        };
        ApiDns dns = new ApiDns(failing);

        List<InetAddress> result = dns.lookup(ApiDns.API_HOST);
        assertEquals(1, result.size());
        assertEquals(ApiDns.API_FALLBACK_IPV4, result.get(0).getHostAddress());
        // Hostname retained for TLS SNI
        assertEquals(ApiDns.API_HOST, result.get(0).getHostName());
    }

    @Test
    public void lookup_otherHosts_stillFailWithoutFallback() {
        Dns failing = hostname -> {
            throw new UnknownHostException(hostname);
        };
        ApiDns dns = new ApiDns(failing);
        boolean failed = false;
        try {
            dns.lookup("example.invalid");
        } catch (UnknownHostException e) {
            failed = true;
        }
        assertTrue(failed);
    }

    @Test
    public void fallbackIp_constantMatches() {
        assertTrue(ApiDns.isFallbackIp("148.113.168.53"));
        assertFalse(ApiDns.isFallbackIp("1.2.3.4"));
    }
}
