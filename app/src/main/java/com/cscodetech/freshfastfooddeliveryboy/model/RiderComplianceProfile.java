package com.cscodetech.freshfastfooddeliveryboy.model;

import com.google.gson.annotations.SerializedName;

@SuppressWarnings("unused")
public class RiderComplianceProfile {

    @SerializedName("status")
    private String status;
    @SerializedName("can_activate")
    private String canActivate;
    @SerializedName("compliance_required")
    private String complianceRequired;
    @SerializedName("has_license")
    private String hasLicense;
    @SerializedName("license_number")
    private String licenseNumber;
    @SerializedName("license_expiry")
    private String licenseExpiry;
    @SerializedName("license_doc_url")
    private String licenseDocUrl;
    @SerializedName("vehicle_plate")
    private String vehiclePlate;
    @SerializedName("vehicle_brand")
    private String vehicleBrand;
    @SerializedName("vehicle_model")
    private String vehicleModel;
    @SerializedName("vehicle_year")
    private String vehicleYear;
    @SerializedName("is_own_vehicle")
    private String isOwnVehicle;
    @SerializedName("ownership_doc_url")
    private String ownershipDocUrl;
    @SerializedName("has_mandatory_insurance")
    private String hasMandatoryInsurance;
    @SerializedName("insurance_expiry")
    private String insuranceExpiry;
    @SerializedName("insurance_doc_url")
    private String insuranceDocUrl;
    @SerializedName("review_note")
    private String reviewNote;
    @SerializedName("submitted_at")
    private String submittedAt;
    @SerializedName("reviewed_at")
    private String reviewedAt;

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getCanActivate() {
        return canActivate;
    }

    public void setCanActivate(String canActivate) {
        this.canActivate = canActivate;
    }

    public String getComplianceRequired() {
        return complianceRequired;
    }

    public void setComplianceRequired(String complianceRequired) {
        this.complianceRequired = complianceRequired;
    }

    public String getHasLicense() {
        return hasLicense;
    }

    public void setHasLicense(String hasLicense) {
        this.hasLicense = hasLicense;
    }

    public String getLicenseNumber() {
        return licenseNumber;
    }

    public void setLicenseNumber(String licenseNumber) {
        this.licenseNumber = licenseNumber;
    }

    public String getLicenseExpiry() {
        return licenseExpiry;
    }

    public void setLicenseExpiry(String licenseExpiry) {
        this.licenseExpiry = licenseExpiry;
    }

    public String getLicenseDocUrl() {
        return licenseDocUrl;
    }

    public void setLicenseDocUrl(String licenseDocUrl) {
        this.licenseDocUrl = licenseDocUrl;
    }

    public String getVehiclePlate() {
        return vehiclePlate;
    }

    public void setVehiclePlate(String vehiclePlate) {
        this.vehiclePlate = vehiclePlate;
    }

    public String getVehicleBrand() {
        return vehicleBrand;
    }

    public void setVehicleBrand(String vehicleBrand) {
        this.vehicleBrand = vehicleBrand;
    }

    public String getVehicleModel() {
        return vehicleModel;
    }

    public void setVehicleModel(String vehicleModel) {
        this.vehicleModel = vehicleModel;
    }

    public String getVehicleYear() {
        return vehicleYear;
    }

    public void setVehicleYear(String vehicleYear) {
        this.vehicleYear = vehicleYear;
    }

    public String getIsOwnVehicle() {
        return isOwnVehicle;
    }

    public void setIsOwnVehicle(String isOwnVehicle) {
        this.isOwnVehicle = isOwnVehicle;
    }

    public String getOwnershipDocUrl() {
        return ownershipDocUrl;
    }

    public void setOwnershipDocUrl(String ownershipDocUrl) {
        this.ownershipDocUrl = ownershipDocUrl;
    }

    public String getHasMandatoryInsurance() {
        return hasMandatoryInsurance;
    }

    public void setHasMandatoryInsurance(String hasMandatoryInsurance) {
        this.hasMandatoryInsurance = hasMandatoryInsurance;
    }

    public String getInsuranceExpiry() {
        return insuranceExpiry;
    }

    public void setInsuranceExpiry(String insuranceExpiry) {
        this.insuranceExpiry = insuranceExpiry;
    }

    public String getInsuranceDocUrl() {
        return insuranceDocUrl;
    }

    public void setInsuranceDocUrl(String insuranceDocUrl) {
        this.insuranceDocUrl = insuranceDocUrl;
    }

    public String getReviewNote() {
        return reviewNote;
    }

    public void setReviewNote(String reviewNote) {
        this.reviewNote = reviewNote;
    }

    public String getSubmittedAt() {
        return submittedAt;
    }

    public void setSubmittedAt(String submittedAt) {
        this.submittedAt = submittedAt;
    }

    public String getReviewedAt() {
        return reviewedAt;
    }

    public void setReviewedAt(String reviewedAt) {
        this.reviewedAt = reviewedAt;
    }

    public boolean isApproved() {
        return "approved".equalsIgnoreCase(status);
    }

    public boolean isSubmitted() {
        return "submitted".equalsIgnoreCase(status);
    }

    public boolean isRejected() {
        return "rejected".equalsIgnoreCase(status);
    }
}
