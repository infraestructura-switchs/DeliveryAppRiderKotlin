package com.cscodetech.freshfastfooddeliveryboy.model;

import com.google.gson.annotations.SerializedName;

import java.util.List;

@SuppressWarnings("unused")
public class PendingOrder {

    @SerializedName("order_data")
    private List<PendingOrderItem> mOrderData;
    @SerializedName("ResponseCode")
    private String mResponseCode;
    @SerializedName("ResponseMsg")
    private String mResponseMsg;
    @SerializedName("Result")
    private String mResult;
    @SerializedName("has_more")
    private String mHasMore;
    @SerializedName("next_offset")
    private String mNextOffset;
    @SerializedName("limit")
    private String mLimit;
    @SerializedName("offset")
    private String mOffset;

    public List<PendingOrderItem> getOrderData() {
        return mOrderData;
    }

    public void setOrderData(List<PendingOrderItem> orderData) {
        mOrderData = orderData;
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

    public boolean hasMore() {
        return "1".equals(mHasMore) || "true".equalsIgnoreCase(mHasMore);
    }

    public int getNextOffset() {
        try {
            return Integer.parseInt(mNextOffset != null ? mNextOffset : "0");
        } catch (Exception e) {
            return 0;
        }
    }
}
