package com.cscodetech.freshfastfooddeliveryboy.retrofit;

import org.junit.Test;

import java.io.IOException;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;

import javax.net.ssl.SSLException;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * Without Application context, mapper returns English fallbacks.
 */
public class ApiErrorMapperTest {

    @Test
    public void mapFailure_timeout() {
        assertEquals(
                "Request timed out. The server did not respond in time.",
                ApiErrorMapper.mapFailure(new SocketTimeoutException("timeout"))
        );
    }

    @Test
    public void mapFailure_unknownHost() {
        String msg = ApiErrorMapper.mapFailure(new UnknownHostException("host"));
        assertTrue(msg.contains(ApiDns.API_HOST));
    }

    @Test
    public void mapFailure_ssl() {
        assertEquals(
                "SSL certificate error while connecting to the server.",
                ApiErrorMapper.mapFailure(new SSLException("ssl"))
        );
    }

    @Test
    public void mapFailure_ioWithMessage() {
        String msg = ApiErrorMapper.mapFailure(new IOException("Connection reset"));
        assertTrue(msg.contains("Connection reset"));
    }

    @Test
    public void mapFailure_null() {
        assertEquals(
                "Unknown error contacting the server.",
                ApiErrorMapper.mapFailure(null)
        );
    }
}
