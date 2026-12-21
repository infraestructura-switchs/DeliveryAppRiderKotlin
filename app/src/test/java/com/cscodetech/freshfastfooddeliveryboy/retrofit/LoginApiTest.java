package com.cscodetech.freshfastfooddeliveryboy.retrofit;

import com.cscodetech.freshfastfooddeliveryboy.model.LoginUser;
import com.google.gson.JsonObject;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * Verifies login request/response contract matches the working curl:
 * POST https://delivery-test1.switchs.co/rapi/login.php
 * {"mobile":"correo@correo.com","password":"1234","imei":"test-postman"}
 */
public class LoginApiTest {

    @Test
    public void loginEndpoint_matchesWorkingCurlUrl() {
        String url = LoginApi.loginEndpointUrl();
        assertNotNull(url);
        assertEquals(APIClient.baseUrl + APIClient.APPEND_URL + "login.php", url);
        assertTrue(url.endsWith("/rapi/login.php"));
        assertFalse(url.contains("//rapi/"));
    }

    @Test
    public void appendUrl_hasNoLeadingSlash() {
        assertFalse(APIClient.APPEND_URL.startsWith("/"));
        assertTrue(APIClient.APPEND_URL.endsWith("/"));
    }

    @Test
    public void buildRequestBody_matchesCurlPayload_withEmail() {
        JsonObject body = LoginApi.buildRequestBody(
                "correo@correo.com",
                "1234",
                "test-postman"
        );

        assertEquals("correo@correo.com", body.get("mobile").getAsString());
        assertEquals("1234", body.get("password").getAsString());
        assertEquals("test-postman", body.get("imei").getAsString());
        assertEquals(3, body.size());
    }

    @Test
    public void buildRequestBody_withPhone_3155421552() {
        JsonObject body = LoginApi.buildRequestBody("3155421552", "1234", "test-imei");

        assertEquals("3155421552", body.get("mobile").getAsString());
        assertEquals("1234", body.get("password").getAsString());
        assertEquals("test-imei", body.get("imei").getAsString());
        assertTrue(LoginApi.isCredentialsValid("3155421552", "1234"));
    }

    @Test
    public void parseResponse_phoneLoginRejectedByServer_isNotSuccess() {
        // Observed API response for mobile 3155421552 / password 1234
        String json = "{"
                + "\"ResponseCode\":\"401\","
                + "\"Result\":\"false\","
                + "\"ResponseMsg\":\"Something Went Wrong!\""
                + "}";

        LoginUser user = LoginApi.parseResponse(json);
        assertNotNull(user);
        assertEquals("401", user.getResponseCode());
        assertEquals("false", user.getResult());
        assertEquals("Something Went Wrong!", user.getResponseMsg());
        assertFalse(LoginApi.isSuccess(user));
    }

    @Test
    public void buildRequestBody_trimsEmailOrMobile() {
        JsonObject body = LoginApi.buildRequestBody("  correo@correo.com  ", "1234", "imei");
        assertEquals("correo@correo.com", body.get("mobile").getAsString());
    }

    @Test
    public void isCredentialsValid_acceptsEmailOrPhone() {
        assertTrue(LoginApi.isCredentialsValid("correo@correo.com", "1234"));
        assertTrue(LoginApi.isCredentialsValid("3155421552", "1234"));
        assertFalse(LoginApi.isCredentialsValid("  ", "1234"));
        assertFalse(LoginApi.isCredentialsValid("correo@correo.com", ""));
        assertFalse(LoginApi.isCredentialsValid(null, "1234"));
    }

    @Test
    public void parseResponse_successWithRider_isSuccess() {
        String json = "{"
                + "\"ResponseCode\":\"200\","
                + "\"Result\":\"true\","
                + "\"ResponseMsg\":\"Login Successfully\","
                + "\"token\":\"synthetic-session-token-001\","
                + "\"currency\":\"$\","
                + "\"currency_config\":{\"id\":\"21\",\"currency_name\":\"Peso\",\"currency_code\":\"COP\",\"currency_symbol\":\"$\",\"currency_position\":\"left\",\"no_of_decimal\":\"2\",\"thousand_separator\":\",\",\"decimal_separator\":\".\",\"exchange_rate\":\"\",\"usd_price\":\"\",\"is_cryptocurrency\":\"no\"},"
                + "\"rider\":{\"id\":\"1\",\"name\":\"Rider\",\"mobile\":\"correo@correo.com\",\"status\":\"1\"}"
                + "}";

        LoginUser user = LoginApi.parseResponse(json);
        assertNotNull(user);
        assertEquals("true", user.getResult());
        assertEquals("Login Successfully", user.getResponseMsg());
        assertNotNull(user.getUser());
        assertEquals("correo@correo.com", user.getUser().getMobile());
        assertEquals("$", user.getCurrency());
        assertNotNull(user.getCurrencyConfig());
        assertEquals("21", user.getCurrencyConfig().getId());
        assertEquals("COP", user.getCurrencyConfig().getCurrencyCode());
        assertEquals("left", user.getCurrencyConfig().getCurrencyPosition());
        assertTrue(LoginApi.isSuccess(user));
    }

    @Test
    public void parseResponse_trueWithRiderButMissingToken_isNotSuccess() {
        String json = "{"
                + "\"ResponseCode\":\"200\","
                + "\"Result\":\"true\","
                + "\"ResponseMsg\":\"Login Successfully\","
                + "\"rider\":{\"id\":\"1\",\"name\":\"Rider\",\"mobile\":\"correo@correo.com\",\"status\":\"1\"}"
                + "}";

        LoginUser user = LoginApi.parseResponse(json);
        assertNotNull(user);
        assertNotNull(user.getUser());
        assertFalse(LoginApi.isSuccess(user));
    }

    @Test
    public void parseResponse_serverRejection_isNotSuccess() {
        String json = "{"
                + "\"ResponseCode\":\"401\","
                + "\"Result\":\"false\","
                + "\"ResponseMsg\":\"Something Went Wrong!\""
                + "}";

        LoginUser user = LoginApi.parseResponse(json);
        assertNotNull(user);
        assertEquals("false", user.getResult());
        assertFalse(LoginApi.isSuccess(user));
    }

    @Test
    public void parseResponse_trueWithoutRider_isNotSuccess() {
        String json = "{\"ResponseCode\":\"200\",\"Result\":\"true\",\"ResponseMsg\":\"OK\"}";
        LoginUser user = LoginApi.parseResponse(json);
        assertFalse(LoginApi.isSuccess(user));
    }
}
