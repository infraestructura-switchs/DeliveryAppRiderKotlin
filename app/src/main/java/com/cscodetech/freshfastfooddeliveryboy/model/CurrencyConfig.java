package com.cscodetech.freshfastfooddeliveryboy.model;

import com.google.gson.annotations.SerializedName;

@SuppressWarnings("unused")
public class CurrencyConfig {

    @SerializedName("id")
    private String id;

    @SerializedName("currency_name")
    private String currencyName;

    @SerializedName("currency_code")
    private String currencyCode;

    @SerializedName("currency_symbol")
    private String currencySymbol;

    @SerializedName("currency_position")
    private String currencyPosition;

    @SerializedName("no_of_decimal")
    private String noOfDecimal;

    @SerializedName("thousand_separator")
    private String thousandSeparator;

    @SerializedName("decimal_separator")
    private String decimalSeparator;

    @SerializedName("exchange_rate")
    private String exchangeRate;

    @SerializedName("usd_price")
    private String usdPrice;

    @SerializedName("is_cryptocurrency")
    private String isCryptocurrency;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getCurrencyName() {
        return currencyName;
    }

    public void setCurrencyName(String currencyName) {
        this.currencyName = currencyName;
    }

    public String getCurrencyCode() {
        return currencyCode;
    }

    public void setCurrencyCode(String currencyCode) {
        this.currencyCode = currencyCode;
    }

    public String getCurrencySymbol() {
        return currencySymbol;
    }

    public void setCurrencySymbol(String currencySymbol) {
        this.currencySymbol = currencySymbol;
    }

    public String getCurrencyPosition() {
        return currencyPosition;
    }

    public void setCurrencyPosition(String currencyPosition) {
        this.currencyPosition = currencyPosition;
    }

    public String getNoOfDecimal() {
        return noOfDecimal;
    }

    public void setNoOfDecimal(String noOfDecimal) {
        this.noOfDecimal = noOfDecimal;
    }

    public String getThousandSeparator() {
        return thousandSeparator;
    }

    public void setThousandSeparator(String thousandSeparator) {
        this.thousandSeparator = thousandSeparator;
    }

    public String getDecimalSeparator() {
        return decimalSeparator;
    }

    public void setDecimalSeparator(String decimalSeparator) {
        this.decimalSeparator = decimalSeparator;
    }

    public String getExchangeRate() {
        return exchangeRate;
    }

    public void setExchangeRate(String exchangeRate) {
        this.exchangeRate = exchangeRate;
    }

    public String getUsdPrice() {
        return usdPrice;
    }

    public void setUsdPrice(String usdPrice) {
        this.usdPrice = usdPrice;
    }

    public String getIsCryptocurrency() {
        return isCryptocurrency;
    }

    public void setIsCryptocurrency(String isCryptocurrency) {
        this.isCryptocurrency = isCryptocurrency;
    }
}
