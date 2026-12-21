package com.cscodetech.freshfastfooddeliveryboy.model;

import com.google.gson.annotations.SerializedName;
import java.math.BigDecimal;
import java.sql.Timestamp;

@SuppressWarnings("unused")
public class RechargeDeliveryBoy {

    @SerializedName("recharge_deliveryboy_id")
    private Integer rechargeDeliveryBoyId;

    @SerializedName("rider_id")
    private Integer riderId;

    @SerializedName("reload_date")
    private Timestamp reloadDate;

    @SerializedName("status")
    private String status;

    @SerializedName("amount")
    private BigDecimal amount;

    @SerializedName("total")
    private BigDecimal total;

    @SerializedName("img")  // Nuevo campo para la imagen
    private String img;

    @SerializedName("created_at")
    private Timestamp createdAt;

    @SerializedName("updated_at")
    private Timestamp updatedAt;

    public RechargeDeliveryBoy(Integer riderId, BigDecimal amount, BigDecimal total, String img) {
        this.riderId = riderId;
        this.amount = amount;
        this.total = total;
        this.img = img;
        this.status = "Activo";
        this.reloadDate = new Timestamp(System.currentTimeMillis());
        this.createdAt = new Timestamp(System.currentTimeMillis());
        this.updatedAt = new Timestamp(System.currentTimeMillis());
    }

    // Getters y Setters
    public Integer getRechargeDeliveryBoyId() {
        return rechargeDeliveryBoyId;
    }

    public void setRechargeDeliveryBoyId(Integer rechargeDeliveryBoyId) {
        this.rechargeDeliveryBoyId = rechargeDeliveryBoyId;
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

    public BigDecimal getTotal() {
        return total;
    }

    public void setTotal(BigDecimal total) {
        this.total = total;
    }

    public String getImg() {
        return img;
    }

    public void setImg(String img) {
        this.img = img;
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
