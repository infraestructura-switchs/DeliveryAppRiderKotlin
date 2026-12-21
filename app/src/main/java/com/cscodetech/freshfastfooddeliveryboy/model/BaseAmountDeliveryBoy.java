package com.cscodetech.freshfastfooddeliveryboy.model;

import com.google.gson.annotations.SerializedName;

import java.math.BigDecimal;
import java.sql.Timestamp;

public class BaseAmountDeliveryBoy {

    @SerializedName("base_amount_deliveryboy_id")
    private Integer baseAmountDeliveryBoyId;

    @SerializedName("rider_id")
    private Integer riderId;

    @SerializedName("reload_date")
    private Timestamp reloadDate;

    @SerializedName("status")
    private String status;

    @SerializedName("amount")
    private BigDecimal amount;

    @SerializedName("created_at")
    private Timestamp createdAt;

    @SerializedName("updated_at")
    private Timestamp updatedAt;

    public BaseAmountDeliveryBoy(Integer riderId, BigDecimal amount) {
        this.riderId = riderId;
        this.amount = amount;
        this.status = "Activo";
        this.reloadDate = new Timestamp(System.currentTimeMillis());
        this.createdAt = new Timestamp(System.currentTimeMillis());
        this.updatedAt = new Timestamp(System.currentTimeMillis());
    }

    // Getters y Setters
    public Integer getBaseAmountDeliveryBoyId() {
        return baseAmountDeliveryBoyId;
    }

    public void setBaseAmountDeliveryBoyId(Integer baseAmountDeliveryBoyId) {
        this.baseAmountDeliveryBoyId = baseAmountDeliveryBoyId;
    }

    public Integer getRiderId() {
        return riderId;
    }

    public void setRiderId(Integer riderId) {
        this.riderId = riderId;
    }

    public Timestamp getReloadDate() {
        return reloadDate;
    }

    public void setReloadDate(Timestamp reloadDate) {
        this.reloadDate = reloadDate;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public Timestamp getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Timestamp createdAt) {
        this.createdAt = createdAt;
    }

    public Timestamp getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Timestamp updatedAt) {
        this.updatedAt = updatedAt;
    }
}
