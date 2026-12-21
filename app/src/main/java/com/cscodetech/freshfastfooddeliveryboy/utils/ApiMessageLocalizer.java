package com.cscodetech.freshfastfooddeliveryboy.utils;

import android.content.Context;

import com.cscodetech.freshfastfooddeliveryboy.R;

/**
 * Maps common English API ResponseMsg values to localized strings.
 * Unknown messages are returned as-is (often already localized by the backend).
 */
public final class ApiMessageLocalizer {

    private ApiMessageLocalizer() {
    }

    public static String localize(Context context, String rawMessage) {
        if (context == null || rawMessage == null || rawMessage.trim().isEmpty()) {
            return rawMessage == null ? "" : rawMessage;
        }
        String key = rawMessage.trim().toLowerCase();
        if (key.contains("pending admin approval")) {
            return context.getString(R.string.cash_pending_approval);
        }
        if (key.contains("vehicle profile is pending admin approval")) {
            return context.getString(R.string.compliance_banner_pending);
        }
        if (key.contains("vehicle profile was rejected")) {
            return context.getString(R.string.compliance_banner_rejected_short);
        }
        if (key.contains("complete and submit your vehicle profile")) {
            return context.getString(R.string.compliance_banner_required);
        }
        if (key.contains("license is required") || key.contains("upload your license")) {
            return context.getString(R.string.compliance_error_license);
        }
        if (key.contains("vehicle plate is required") || key.contains("vehicle brand is required")) {
            return context.getString(R.string.compliance_error_vehicle);
        }
        if (key.contains("ownership or authorization")) {
            return context.getString(R.string.compliance_error_ownership);
        }
        if (key.contains("mandatory insurance") || key.contains("soat")) {
            return context.getString(R.string.compliance_error_insurance);
        }
        if (key.contains("manual cash movements are not allowed")) {
            return context.getString(R.string.cash_manual_not_allowed);
        }
        if (key.contains("something went wrong")) {
            return context.getString(R.string.api_msg_something_wrong);
        }
        if (key.contains("login successfully") || key.contains("login success")) {
            return context.getString(R.string.api_msg_login_success);
        }
        if (key.contains("invalid") && (key.contains("password") || key.contains("mobile") || key.contains("email") || key.contains("credential"))) {
            return context.getString(R.string.api_msg_invalid_credentials);
        }
        if (key.contains("current password incorrect")) {
            return context.getString(R.string.error_enter_password);
        }
        if (key.contains("passwords do not match")) {
            return context.getString(R.string.error_password_mismatch);
        }
        if (key.contains("password too short")) {
            return context.getString(R.string.error_password_short);
        }
        if (key.contains("otp expired") || key.contains("invalid otp") || key.contains("too many attempts")) {
            return context.getString(R.string.error_otp_invalid);
        }
        if (key.contains("password changed") || key.contains("password updated")) {
            return context.getString(R.string.api_msg_success);
        }
        if (key.contains("successfully") || key.equals("success")) {
            return context.getString(R.string.api_msg_success);
        }
        if (key.contains("no data") || key.contains("not found")) {
            return context.getString(R.string.api_msg_no_data);
        }
        return rawMessage;
    }
}
