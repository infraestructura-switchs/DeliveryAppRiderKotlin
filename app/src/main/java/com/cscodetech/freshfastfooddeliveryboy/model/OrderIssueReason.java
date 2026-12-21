package com.cscodetech.freshfastfooddeliveryboy.model;

import com.google.gson.annotations.SerializedName;

public class OrderIssueReason {

    @SerializedName("id")
    private String id;
    @SerializedName("code")
    private String code;
    @SerializedName("title")
    private String title;

    public String getId() {
        return id == null ? "" : id;
    }

    public String getCode() {
        return code == null ? "" : code;
    }

    public String getTitle() {
        return title == null ? "" : title.trim();
    }
}
