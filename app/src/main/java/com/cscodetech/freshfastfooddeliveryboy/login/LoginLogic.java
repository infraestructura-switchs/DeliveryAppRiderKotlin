package com.cscodetech.freshfastfooddeliveryboy.login;

import com.cscodetech.freshfastfooddeliveryboy.model.LoginUser;
import com.cscodetech.freshfastfooddeliveryboy.model.User;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

/**
 * Pure login helpers (no Android UI) so unit tests can verify behavior.
 */
public final class LoginLogic {

    public enum Outcome {
        SUCCESS,
        REJECTED,
        INVALID_RESPONSE,
        NETWORK_ERROR
    }

    public static final class Evaluated {
        public final Outcome outcome;
        public final String message;
        public final LoginUser loginUser;

        public Evaluated(Outcome outcome, String message, LoginUser loginUser) {
            this.outcome = outcome;
            this.message = message;
            this.loginUser = loginUser;
        }
    }

    private LoginLogic() {
    }

    public static String trim(String value) {
        return value == null ? "" : value.trim();
    }

    public static boolean hasValidCredentials(String mobile, String password) {
        return !trim(mobile).isEmpty() && !trim(password).isEmpty();
    }

    public static JsonObject buildLoginBody(String mobile, String password, String imei) {
        JsonObject body = new JsonObject();
        body.addProperty("mobile", trim(mobile));
        body.addProperty("password", trim(password));
        body.addProperty("imei", imei == null ? "" : imei);
        return body;
    }

    public static String loginEndpoint(String baseUrl, String appendUrl) {
        String base = baseUrl == null ? "" : baseUrl;
        String append = appendUrl == null ? "" : appendUrl;
        if (!base.endsWith("/") && !append.startsWith("/")) {
            return base + "/" + append + "login.php";
        }
        return base + append + "login.php";
    }

    public static Evaluated evaluate(JsonObject result, String lastError) {
        if (result == null) {
            String detail = (lastError != null && !lastError.isEmpty())
                    ? lastError
                    : "Sin respuesta del servidor. Revisa la conexión.";
            return new Evaluated(Outcome.NETWORK_ERROR, detail, null);
        }

        LoginUser response = new Gson().fromJson(result, LoginUser.class);
        if (response == null || response.getResult() == null) {
            return new Evaluated(Outcome.INVALID_RESPONSE, "Respuesta inválida del servidor", null);
        }

        String msg = response.getResponseMsg() != null
                ? response.getResponseMsg()
                : "Error de autenticación";

        if (!"true".equalsIgnoreCase(response.getResult())) {
            return new Evaluated(Outcome.REJECTED, msg, response);
        }

        if (response.getUser() == null) {
            return new Evaluated(Outcome.INVALID_RESPONSE, "Login OK pero sin datos de usuario", response);
        }

        return new Evaluated(Outcome.SUCCESS, msg, response);
    }

    public static boolean isRiderActive(User user) {
        return user != null
                && user.getStatus() != null
                && user.getStatus().equalsIgnoreCase("1");
    }
}
