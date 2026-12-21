
package com.cscodetech.freshfastfooddeliveryboy.model;

import android.os.Parcel;
import android.os.Parcelable;

import com.google.gson.annotations.SerializedName;

import java.util.ArrayList;

@SuppressWarnings("unused")
public class PendingOrderItem implements Parcelable {

    @SerializedName("astatus")
    private String mAstatus;
    @SerializedName("d_charge")
    private String mDCharge;
    @SerializedName("delivery")
    private String mDelivery;
    @SerializedName("email")
    private String mEmail;
    @SerializedName("mobile")
    private String mMobile;
    @SerializedName("name")
    private String mName;
    @SerializedName("odate")
    private String mOdate;
    @SerializedName("ddate")
    private String mDdate;
    @SerializedName("p_method")
    private String mPMethod;
    @SerializedName("pickup")
    private String mPickup;
    @SerializedName("productinfo")
    private ArrayList<Productinfo> mProductinfo;
    @SerializedName("status")
    private String mStatus;
    @SerializedName("timesloat")
    private String mTimesloat;
    @SerializedName("total")
    private String mTotal;

    @SerializedName("sign")
    private String sign;

    @SerializedName("orderid")
    private String orderid;

    @SerializedName("payment_timing")
    private String paymentTiming;

    @SerializedName("payment_status")
    private String paymentStatus;

    @SerializedName("collect_payment")
    private Boolean collectPayment;

    @SerializedName("collected_p_method")
    private String collectedPMethod;

    @SerializedName("collected_amount")
    private String collectedAmount;

    @SerializedName("change_amount")
    private String changeAmount;

    @SerializedName("dest_lng")
    private Double destLng;

    @SerializedName("dest_lat")
    private Double destLat;

    public PendingOrderItem() {
    }

    protected PendingOrderItem(Parcel in) {
        mAstatus = in.readString();
        mDCharge = in.readString();
        mDelivery = in.readString();
        mEmail = in.readString();
        mMobile = in.readString();
        mName = in.readString();
        mOdate = in.readString();
        mDdate = in.readString();
        mPMethod = in.readString();
        mPickup = in.readString();
        mStatus = in.readString();
        mTimesloat = in.readString();
        mTotal = in.readString();
        orderid = in.readString();
        sign = in.readString();
        paymentTiming = in.readString();
        paymentStatus = in.readString();
        byte collectFlag = in.readByte();
        collectPayment = collectFlag == 0 ? null : collectFlag == 1;
        collectedPMethod = in.readString();
        collectedAmount = in.readString();
        changeAmount = in.readString();
        destLat = in.readByte() == 0 ? null : in.readDouble();
        destLng = in.readByte() == 0 ? null : in.readDouble();
    }

    public static final Creator<PendingOrderItem> CREATOR = new Creator<PendingOrderItem>() {
        @Override
        public PendingOrderItem createFromParcel(Parcel in) {
            return new PendingOrderItem(in);
        }

        @Override
        public PendingOrderItem[] newArray(int size) {
            return new PendingOrderItem[size];
        }
    };

    public String getOrderid() {
        return orderid;
    }

    public void setOrderid(String orderid) {
        this.orderid = orderid;
    }

    public String getAstatus() {
        return mAstatus;
    }

    public void setAstatus(String astatus) {
        mAstatus = astatus;
    }

    public String getDCharge() {
        return mDCharge;
    }

    public void setDCharge(String dCharge) {
        mDCharge = dCharge;
    }

    public String getDelivery() {
        return mDelivery;
    }

    public void setDelivery(String delivery) {
        mDelivery = delivery;
    }

    public String getEmail() {
        return mEmail;
    }

    public void setEmail(String email) {
        mEmail = email;
    }

    public String getMobile() {
        return mMobile;
    }

    public void setMobile(String mobile) {
        mMobile = mobile;
    }

    public String getName() {
        return mName;
    }

    public void setName(String name) {
        mName = name;
    }

    public String getOdate() {
        return mOdate;
    }

    public void setOdate(String odate) {
        mOdate = odate;
    }

    public String getDdate() {
        return mDdate;
    }

    public void setDdate(String ddate) {
        mDdate = ddate;
    }

    public String getStatusRaw() {
        return mStatus == null ? "" : mStatus;
    }

    public String getPMethod() {
        return mPMethod;
    }

    public void setPMethod(String pMethod) {
        mPMethod = pMethod;
    }

    public String getPickup() {
        return mPickup;
    }

    public void setPickup(String pickup) {
        mPickup = pickup;
    }

    public ArrayList<Productinfo> getProductinfo() {
        if (mProductinfo == null) {
            mProductinfo = new ArrayList<>();
        }
        return mProductinfo;
    }

    public void setProductinfo(ArrayList<Productinfo> productinfo) {
        mProductinfo = productinfo;
    }

    public String getStatus() {
        if (mStatus == null || mStatus.isEmpty()) {
            return "";
        }
        return mStatus.substring(0, 1).toUpperCase() + mStatus.substring(1).toLowerCase();
    }

    public void setStatus(String status) {
        mStatus = status;
    }

    public String getTimesloat() {
        return mTimesloat;
    }

    public void setTimesloat(String timesloat) {
        mTimesloat = timesloat;
    }

    public String getTotal() {
        return mTotal;
    }

    public void setTotal(String total) {
        mTotal = total;
    }

    public String getSign() {
        return sign;
    }

    public void setSign(String sign) {
        this.sign = sign;
    }

    public String getPaymentTiming() {
        return paymentTiming == null ? "on_delivery" : paymentTiming;
    }

    public void setPaymentTiming(String paymentTiming) {
        this.paymentTiming = paymentTiming;
    }

    public String getPaymentStatus() {
        return paymentStatus == null ? "pending" : paymentStatus;
    }

    public void setPaymentStatus(String paymentStatus) {
        this.paymentStatus = paymentStatus;
    }

    public boolean shouldCollectPayment() {
        if (collectPayment != null) {
            return collectPayment;
        }
        return "on_delivery".equalsIgnoreCase(getPaymentTiming())
                && !"paid".equalsIgnoreCase(getPaymentStatus());
    }

    public Boolean getCollectPayment() {
        return collectPayment;
    }

    public void setCollectPayment(Boolean collectPayment) {
        this.collectPayment = collectPayment;
    }

    public String getCollectedPMethod() {
        return collectedPMethod;
    }

    public void setCollectedPMethod(String collectedPMethod) {
        this.collectedPMethod = collectedPMethod;
    }

    public String getCollectedAmount() {
        return collectedAmount;
    }

    public void setCollectedAmount(String collectedAmount) {
        this.collectedAmount = collectedAmount;
    }

    public String getChangeAmount() {
        return changeAmount;
    }

    public void setChangeAmount(String changeAmount) {
        this.changeAmount = changeAmount;
    }

    public Double getDestLat() {
        return destLat;
    }

    public void setDestLat(Double destLat) {
        this.destLat = destLat;
    }

    public Double getDestLng() {
        return destLng;
    }

    public void setDestLng(Double destLng) {
        this.destLng = destLng;
    }

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeString(mAstatus);
        dest.writeString(mDCharge);
        dest.writeString(mDelivery);
        dest.writeString(mEmail);
        dest.writeString(mMobile);
        dest.writeString(mName);
        dest.writeString(mOdate);
        dest.writeString(mDdate);
        dest.writeString(mPMethod);
        dest.writeString(mPickup);
        dest.writeString(mStatus);
        dest.writeString(mTimesloat);
        dest.writeString(mTotal);
        dest.writeString(orderid);
        dest.writeString(sign);
        dest.writeString(paymentTiming);
        dest.writeString(paymentStatus);
        if (collectPayment == null) {
            dest.writeByte((byte) 0);
        } else {
            dest.writeByte((byte) (collectPayment ? 1 : 2));
        }
        dest.writeString(collectedPMethod);
        dest.writeString(collectedAmount);
        dest.writeString(changeAmount);
        if (destLat == null) {
            dest.writeByte((byte) 0);
        } else {
            dest.writeByte((byte) 1);
            dest.writeDouble(destLat);
        }
        if (destLng == null) {
            dest.writeByte((byte) 0);
        } else {
            dest.writeByte((byte) 1);
            dest.writeDouble(destLng);
        }
    }
}
