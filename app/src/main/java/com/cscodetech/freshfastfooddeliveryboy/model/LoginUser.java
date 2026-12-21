package com.cscodetech.freshfastfooddeliveryboy.model;

import com.google.gson.annotations.SerializedName;

@SuppressWarnings("unused")
public class LoginUser {

    @SerializedName("ResponseCode")
    private String mResponseCode;
    @SerializedName("ResponseMsg")
    private String mResponseMsg;
    @SerializedName("Result")
    private String mResult;
    @SerializedName("rider")
    private User mUser;
    @SerializedName("d_charge")
    private String dCharge;

    @SerializedName("currency")
    private String currency;

    @SerializedName("token")
    private String token;

    @SerializedName("currency_config")
    private CurrencyConfig currencyConfig;

    @SerializedName("compliance_status")
    private String complianceStatus;

    @SerializedName("compliance_required")
    private String complianceRequired;

    @SerializedName("compliance_can_activate")
    private String complianceCanActivate;

    @SerializedName("compliance")
    private RiderComplianceProfile compliance;

    public int getdCharge() {
        try {
            if (dCharge == null || dCharge.isEmpty()) {
                return 0;
            }
            return (int) Double.parseDouble(dCharge);
        } catch (Exception e) {
            return 0;
        }
    }

    public void setdCharge(int dCharge) {
        this.dCharge = String.valueOf(dCharge);
    }

    public String getResponseCode() {
        return mResponseCode;
    }

    public void setResponseCode(String responseCode) {
        mResponseCode = responseCode;
    }

    public String getResponseMsg() {
        return mResponseMsg;
    }

    public void setResponseMsg(String responseMsg) {
        mResponseMsg = responseMsg;
    }

    public String getResult() {
        return mResult;
    }

    public void setResult(String result) {
        mResult = result;
    }

    public User getUser() {
        return mUser;
    }

    public void setUser(User user) {
        mUser = user;
    }

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public CurrencyConfig getCurrencyConfig() {
        return currencyConfig;
    }

    public void setCurrencyConfig(CurrencyConfig currencyConfig) {
        this.currencyConfig = currencyConfig;
    }

    public String getComplianceStatus() {
        return complianceStatus;
    }

    public void setComplianceStatus(String complianceStatus) {
        this.complianceStatus = complianceStatus;
    }

    public String getComplianceRequired() {
        return complianceRequired;
    }

    public void setComplianceRequired(String complianceRequired) {
        this.complianceRequired = complianceRequired;
    }

    public String getComplianceCanActivate() {
        return complianceCanActivate;
    }

    public void setComplianceCanActivate(String complianceCanActivate) {
        this.complianceCanActivate = complianceCanActivate;
    }

    public RiderComplianceProfile getCompliance() {
        return compliance;
    }

    public void setCompliance(RiderComplianceProfile compliance) {
        this.compliance = compliance;
    }
}
