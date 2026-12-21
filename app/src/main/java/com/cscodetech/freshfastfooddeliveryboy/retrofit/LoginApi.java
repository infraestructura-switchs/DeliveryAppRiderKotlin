package com.cscodetech.freshfastfooddeliveryboy.retrofit;

import com.cscodetech.freshfastfooddeliveryboy.model.LoginUser;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

/**
 * Builds and interprets login API requests/responses.
 * Matches the working Postman/curl contract:
 * POST {base}/rapi/login.php
 * {"mobile":"<email|phone>","password":"...","imei":"..."}
 */
public final class LoginApi {

    private static final Gson GSON = new Gson();

    private LoginApi() {
    }

    public static String loginEndpointUrl() {
        return APIClient.baseUrl + APIClient.APPEND_URL + "login.php";
    }

    public static JsonObject buildRequestBody(String mobileOrEmail, String password, String imei) {
        String mobile = mobileOrEmail == null ? "" : mobileOrEmail.trim();
        String pass = password == null ? "" : password;
        String device = imei == null ? "" : imei;

        JsonObject body = new JsonObject();
        body.addProperty("mobile", mobile);
        body.addProperty("password", pass);
        body.addProperty("imei", device);
        return body;
    }

    public static LoginUser parseResponse(JsonObject json) {
        if (json == null) {
            return null;
        }
        return GSON.fromJson(json, LoginUser.class);
    }

    public static LoginUser parseResponse(String rawJson) {
        if (rawJson == null || rawJson.trim().isEmpty()) {
            return null;
        }
        return GSON.fromJson(rawJson, LoginUser.class);
    }

    public static boolean isSuccess(LoginUser response) {
        return response != null
                && response.getResult() != null
                && "true".equalsIgnoreCase(response.getResult())
                && response.getUser() != null
                && response.getToken() != null
                && !response.getToken().trim().isEmpty();
    }

    public static boolean isCredentialsValid(String mobileOrEmail, String password) {
        return mobileOrEmail != null && !mobileOrEmail.trim().isEmpty()
                && password != null && !password.isEmpty();
    }
}
