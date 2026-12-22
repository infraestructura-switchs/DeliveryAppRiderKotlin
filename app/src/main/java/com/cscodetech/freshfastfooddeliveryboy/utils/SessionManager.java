package com.cscodetech.freshfastfooddeliveryboy.utils;

import android.content.Context;
import android.content.SharedPreferences;
import android.preference.PreferenceManager;

import com.cscodetech.freshfastfooddeliveryboy.model.CurrencyConfig;
import com.cscodetech.freshfastfooddeliveryboy.model.RiderComplianceProfile;
import com.cscodetech.freshfastfooddeliveryboy.model.User;
import com.google.gson.Gson;

public class SessionManager {
    private final SharedPreferences mPrefs;
    private static final String KEY_ENV_NAMESPACE = "chasqui_env_namespace";
    public static String userdata = "riderdata";
    public static String currncy = "currncy";
    public static String currencyConfig = "currency_config";
    /** Session flag: stay logged in until explicit logout. */
    public static final String KEY_LOGGED_IN = "rlogin";
    public static final String KEY_TOKEN = "session_token";
    public static final String KEY_REMEMBER_USER = "remember_user";
    public static final String KEY_REMEMBER_PASS = "remember_pass";
    public static final String KEY_REMEMBER_CHECKED = "remember_checked";
    public static final String KEY_COMPLIANCE_STATUS = "compliance_status";
    public static final String KEY_COMPLIANCE_CAN_ACTIVATE = "compliance_can_activate";
    public static final String KEY_COMPLIANCE_PROFILE = "compliance_profile";
    public static final String KEY_CHECKIN_NEIGHBORHOOD = "checkin_neighborhood";
    public static final String KEY_CHECKIN_NEIGHBORHOOD_ID = "checkin_neighborhood_id";

    public SessionManager(Context context) {
        mPrefs = PreferenceManager.getDefaultSharedPreferences(context);
        // Scrub any legacy plaintext password from previous versions.
        if (mPrefs.contains(KEY_REMEMBER_PASS)) {
            mPrefs.edit().remove(KEY_REMEMBER_PASS).apply();
        }
        enforceEnvironmentIsolation();
    }

    private void enforceEnvironmentIsolation() {
        String activeNs = com.cscodetech.freshfastfooddeliveryboy.core.network.ApiEnvironment.sessionNamespace();
        String storedNs = mPrefs.getString(KEY_ENV_NAMESPACE, "");
        if (!storedNs.isEmpty() && !storedNs.equals(activeNs)) {
            logoutUser();
        }
        if (!activeNs.equals(mPrefs.getString(KEY_ENV_NAMESPACE, ""))) {
            mPrefs.edit().putString(KEY_ENV_NAMESPACE, activeNs).apply();
        }
    }

    public void setStringData(String key, String val) {
        if (KEY_TOKEN.equals(key)) {
            SecureTokenStore.saveToken(mPrefs, KEY_TOKEN, val);
            return;
        }
        if (KEY_REMEMBER_PASS.equals(key)) {
            mPrefs.edit().remove(KEY_REMEMBER_PASS).apply();
            return;
        }
        mPrefs.edit().putString(key, val).apply();
    }

    public String getStringData(String key) {
        if (KEY_TOKEN.equals(key)) {
            return SecureTokenStore.readToken(mPrefs, KEY_TOKEN);
        }
        if (KEY_REMEMBER_PASS.equals(key)) {
            return "";
        }
        return mPrefs.getString(key, "");
    }

    public void setBooleanData(String key, Boolean val) {
        mPrefs.edit().putBoolean(key, val).apply();
    }

    public boolean getBooleanData(String key) {
        return mPrefs.getBoolean(key, false);
    }

    public void setIntData(String key, int val) {
        mPrefs.edit().putInt(key, val).apply();
    }

    public int getIntData(String key) {
        return mPrefs.getInt(key, 0);
    }

    public void setUserDetails(String key, User val) {
        if (val != null) {
            // SEC-04: never persist plaintext password inside cached rider JSON
            val.setPassword("");
        }
        mPrefs.edit().putString(userdata, new Gson().toJson(val)).apply();
    }

    public User getUserDetails(String key) {
        String raw = mPrefs.getString(userdata, "");
        if (raw == null || raw.trim().isEmpty()) {
            return null;
        }
        try {
            return new Gson().fromJson(raw, User.class);
        } catch (Exception e) {
            return null;
        }
    }

    /** True when a rider session is stored locally (survives app restarts). */
    public boolean isLoggedIn() {
        if (!getBooleanData(KEY_LOGGED_IN)) {
            return false;
        }
        // API session auth requires Bearer token; empty token = dead session (e.g. upgrade).
        if (!hasSessionToken()) {
            return false;
        }
        User user = getUserDetails("");
        return user != null && user.getId() != null && !user.getId().trim().isEmpty();
    }

    public boolean hasSessionToken() {
        String token = getStringData(KEY_TOKEN);
        return token != null && !token.trim().isEmpty();
    }

    /** Persist session after successful login. Always stays until logoutUser(). */
    public void saveLoginSession(User user, String currency, boolean rememberCredentials, String loginId, String password, String sessionToken) {
        if (user != null) {
            setUserDetails("", user);
        }
        if (currency != null) {
            setStringData(currncy, currency);
        }
        setBooleanData(KEY_LOGGED_IN, true);
        setStringData(KEY_TOKEN, sessionToken != null ? sessionToken : "");
        if (rememberCredentials) {
            setBooleanData(KEY_REMEMBER_CHECKED, true);
            setStringData(KEY_REMEMBER_USER, loginId != null ? loginId : "");
        } else {
            setBooleanData(KEY_REMEMBER_CHECKED, false);
            setStringData(KEY_REMEMBER_USER, "");
        }
        mPrefs.edit().remove(KEY_REMEMBER_PASS).apply();
    }

    public void setCurrencyConfig(CurrencyConfig cfg) {
        setStringData(currencyConfig, cfg == null ? "" : new Gson().toJson(cfg));
    }

    public CurrencyConfig getCurrencyConfig() {
        String raw = getStringData(currencyConfig);
        if (raw != null && !raw.isEmpty()) {
            try {
                CurrencyConfig parsed = new Gson().fromJson(raw, CurrencyConfig.class);
                if (parsed != null) {
                    return parsed;
                }
            } catch (Exception ignored) {
            }
        }
        CurrencyConfig fallback = new CurrencyConfig();
        fallback.setCurrencySymbol(getStringData(currncy));
        fallback.setCurrencyPosition("left");
        fallback.setNoOfDecimal("2");
        fallback.setThousandSeparator(",");
        fallback.setDecimalSeparator(".");
        return fallback;
    }

    public String formatMoney(String amount) {
        return CurrencyFormat.format(amount, getCurrencyConfig());
    }

    public String formatMoney(double amount) {
        return CurrencyFormat.format(amount, getCurrencyConfig());
    }

    public void logoutUser() {
        // Keep only non-sensitive "Remember me" login identifier; never persist passwords.
        boolean remember = getBooleanData(KEY_REMEMBER_CHECKED);
        String rememberUser = getStringData(KEY_REMEMBER_USER);
        String activeNs = com.cscodetech.freshfastfooddeliveryboy.core.network.ApiEnvironment.sessionNamespace();

        SecureTokenStore.clearToken(mPrefs, KEY_TOKEN);
        SharedPreferences.Editor editor = mPrefs.edit().clear()
                .putString(KEY_ENV_NAMESPACE, activeNs)
                .putBoolean(KEY_LOGGED_IN, false);
        if (remember) {
            editor.putBoolean(KEY_REMEMBER_CHECKED, true);
            editor.putString(KEY_REMEMBER_USER, rememberUser);
        }
        editor.commit();
    }

    public void saveComplianceFromLogin(String status, String canActivate, RiderComplianceProfile profile) {
        setStringData(KEY_COMPLIANCE_STATUS, status != null ? status : "draft");
        setStringData(KEY_COMPLIANCE_CAN_ACTIVATE, canActivate != null ? canActivate : "0");
        saveComplianceProfile(profile);
    }

    public void saveComplianceProfile(RiderComplianceProfile profile) {
        if (profile == null) {
            setStringData(KEY_COMPLIANCE_PROFILE, "");
            return;
        }
        setStringData(KEY_COMPLIANCE_STATUS, profile.getStatus() != null ? profile.getStatus() : "draft");
        setStringData(KEY_COMPLIANCE_CAN_ACTIVATE, profile.getCanActivate() != null ? profile.getCanActivate() : "0");
        setStringData(KEY_COMPLIANCE_PROFILE, new Gson().toJson(profile));
    }

    public RiderComplianceProfile getComplianceProfile() {
        String raw = getStringData(KEY_COMPLIANCE_PROFILE);
        if (raw == null || raw.trim().isEmpty()) {
            return null;
        }
        try {
            return new Gson().fromJson(raw, RiderComplianceProfile.class);
        } catch (Exception e) {
            return null;
        }
    }

    public String getComplianceStatus() {
        return getStringData(KEY_COMPLIANCE_STATUS);
    }

    public boolean canActivateCompliance() {
        return "1".equals(getStringData(KEY_COMPLIANCE_CAN_ACTIVATE))
                || "approved".equalsIgnoreCase(getComplianceStatus());
    }

    public boolean needsComplianceOnboarding() {
        String status = getComplianceStatus();
        return status == null || status.isEmpty()
                || "draft".equalsIgnoreCase(status)
                || "rejected".equalsIgnoreCase(status);
    }

    public void saveCheckInNeighborhood(Long neighborhoodId, String neighborhoodName) {
        setStringData(KEY_CHECKIN_NEIGHBORHOOD, neighborhoodName != null ? neighborhoodName : "");
        setStringData(KEY_CHECKIN_NEIGHBORHOOD_ID, neighborhoodId != null ? String.valueOf(neighborhoodId) : "");
    }

    public String getCheckInNeighborhood() {
        return getStringData(KEY_CHECKIN_NEIGHBORHOOD);
    }

    public void clearCheckInNeighborhood() {
        setStringData(KEY_CHECKIN_NEIGHBORHOOD, "");
        setStringData(KEY_CHECKIN_NEIGHBORHOOD_ID, "");
    }
}
