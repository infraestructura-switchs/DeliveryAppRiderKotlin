package com.cscodetech.freshfastfooddeliveryboy.retrofit;

import com.cscodetech.freshfastfooddeliveryboy.R;
import com.cscodetech.freshfastfooddeliveryboy.utils.AppStrings;

import java.io.IOException;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;

import javax.net.ssl.SSLException;

/**
 * Maps network failures to localized user-facing messages.
 */
public final class ApiErrorMapper {

    private ApiErrorMapper() {
    }

    public static String mapFailure(Throwable t) {
        if (t == null) {
            return AppStrings.orFallback(null, R.string.error_unknown_contact,
                    "Unknown error contacting the server.");
        }
        if (t instanceof SocketTimeoutException) {
            return AppStrings.orFallback(null, R.string.error_timeout,
                    "Request timed out. The server did not respond in time.");
        }
        if (t instanceof UnknownHostException) {
            String templated = AppStrings.get(R.string.error_unknown_host, ApiDns.API_HOST);
            if (templated == null || templated.isEmpty()) {
                return "Could not resolve server (" + ApiDns.API_HOST
                        + "). Check Wi‑Fi/data or device DNS.";
            }
            return templated;
        }
        if (t instanceof SSLException) {
            return AppStrings.orFallback(null, R.string.error_ssl,
                    "SSL certificate error while connecting to the server.");
        }
        if (t instanceof IOException) {
            String msg = t.getMessage();
            if (msg != null && !msg.isEmpty()) {
                String network = AppStrings.get(R.string.error_network, msg);
                return network == null || network.isEmpty() ? ("Network error: " + msg) : network;
            }
            return AppStrings.orFallback(null, R.string.error_network_generic,
                    "Network error contacting the server.");
        }
        String msg = t.getMessage();
        return msg != null && !msg.isEmpty()
                ? msg
                : AppStrings.orFallback(null, R.string.error_unknown_contact,
                "Unknown error contacting the server.");
    }
}
