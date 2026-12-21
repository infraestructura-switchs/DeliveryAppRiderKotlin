
package com.cscodetech.freshfastfooddeliveryboy.model;

import android.os.Parcel;
import android.os.Parcelable;

import com.google.gson.annotations.SerializedName;

import java.util.ArrayList;

@SuppressWarnings("unused")
public class Productinfo implements Parcelable {

    @SerializedName("discount")
    private String mDiscount;
    @SerializedName("product_image")
    private String mProductImage;
    @SerializedName("product_name")
    private String mProductName;
    @SerializedName("product_price")
    private String mProductPrice;
    @SerializedName("product_qty")
    private String mProductQty;
    @SerializedName("product_weight")
    private String mProductWeight;

    protected Productinfo(Parcel in) {
        mDiscount = in.readString();
        mProductImage = in.readString();
        mProductName = in.readString();
        mProductPrice = in.readString();
        mProductQty = in.readString();
        mProductWeight = in.readString();
    }

    public static final Creator<Productinfo> CREATOR = new Creator<Productinfo>() {
        @Override
        public Productinfo createFromParcel(Parcel in) {
            return new Productinfo(in);
        }

        @Override
        public Productinfo[] newArray(int size) {
            return new Productinfo[size];
        }
    };

    public String getDiscount() {
        return mDiscount;
    }

    public void setDiscount(String discount) {
        mDiscount = discount;
    }

    public String getProductImage() {
        return mProductImage;
    }

    public void setProductImage(String productImage) {
        mProductImage = productImage;
    }

    public String getProductName() {
        return mProductName;
    }

    public void setProductName(String productName) {
        mProductName = productName;
    }

    public String getProductPrice() {
        return mProductPrice;
    }

    public void setProductPrice(String productPrice) {
        mProductPrice = productPrice;
    }

    public String getProductQty() {
        return mProductQty;
    }

    public int getQtyCount() {
        return parsePositiveInt(mProductQty, 1);
    }

    public void setProductQty(String productQty) {
        mProductQty = productQty;
    }

    public String getProductWeight() {
        return mProductWeight;
    }

    public boolean hasWeight() {
        return mProductWeight != null && !mProductWeight.trim().isEmpty();
    }

    public void setProductWeight(String productWeight) {
        mProductWeight = productWeight;
    }

    public double getDiscountPercent() {
        return parseDoubleOrZero(mDiscount);
    }

    public double getPriceValue() {
        return parseDoubleOrZero(mProductPrice);
    }

    public static ArrayList<Productinfo> nonNull(ArrayList<Productinfo> list) {
        return list == null ? new ArrayList<Productinfo>() : list;
    }

    public static int totalQty(ArrayList<Productinfo> list) {
        int total = 0;
        if (list == null) {
            return 0;
        }
        for (Productinfo item : list) {
            if (item != null) {
                total += item.getQtyCount();
            }
        }
        return total;
    }

    private static int parsePositiveInt(String raw, int fallback) {
        if (raw == null || raw.trim().isEmpty()) {
            return fallback;
        }
        try {
            int value = (int) Double.parseDouble(raw.trim());
            return value > 0 ? value : fallback;
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static double parseDoubleOrZero(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return 0;
        }
        try {
            return Double.parseDouble(raw.trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeString(mDiscount);
        dest.writeString(mProductImage);
        dest.writeString(mProductName);
        dest.writeString(mProductPrice);
        dest.writeString(mProductQty);
        dest.writeString(mProductWeight);
    }
}
