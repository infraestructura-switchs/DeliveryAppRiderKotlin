package com.cscodetech.freshfastfooddeliveryboy.retrofit;


import com.google.gson.JsonObject;

import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.Multipart;
import retrofit2.http.POST;
import retrofit2.http.Part;

public interface UserService {


    @POST(APIClient.APPEND_URL + "login.php")
    Call<JsonObject> getLogin(@Body JsonObject object);

    @POST(APIClient.APPEND_URL + "status.php")
    Call<JsonObject> getStatus(@Body JsonObject object);

    @POST(APIClient.APPEND_URL + "order_status.php")
    Call<JsonObject> orderStatus(@Body JsonObject object);

    @POST(APIClient.APPEND_URL + "olist.php")
    Call<JsonObject> getOlist(@Body JsonObject object);

    @POST(APIClient.APPEND_URL + "order_timeline.php")
    Call<JsonObject> getOrderTimeline(@Body JsonObject object);

    @POST(APIClient.APPEND_URL + "order_issues.php")
    Call<JsonObject> getOrderIssues(@Body JsonObject object);

    @POST(APIClient.APPEND_URL + "complete.php")
    Call<JsonObject> getComplete(@Body JsonObject object);

    @POST(APIClient.APPEND_URL + "noti.php")
    Call<JsonObject> getNoti(@Body JsonObject object);

    @POST(APIClient.APPEND_URL + "ostatus.php")
    Call<JsonObject> getOstatus(@Body JsonObject object);

    @POST(APIClient.APPEND_URL + "payment_methods.php")
    Call<JsonObject> getPaymentMethods(@Body JsonObject object);

    @POST(APIClient.APPEND_URL + "area.php")
    Call<JsonObject> getArea(@Body JsonObject object);

    @POST(APIClient.APPEND_URL + "cities.php")
    Call<JsonObject> getCities(@Body JsonObject object);

    @POST(APIClient.APPEND_URL + "profile.php")
    Call<JsonObject> updateProfile(@Body JsonObject object);

    @POST(APIClient.APPEND_URL + "forgot.php")
    Call<JsonObject> forgotPassword(@Body JsonObject object);

    @POST(APIClient.APPEND_URL + "change_password.php")
    Call<JsonObject> changePassword(@Body JsonObject object);

    @POST(APIClient.APPEND_URL + "identification_documents.php")
    Call<JsonObject> getIdentificationDocuments(@Body JsonObject object);

    @POST(APIClient.APPEND_URL + "neighborhoods.php")
    Call<JsonObject> getNeighborhoods(@Body JsonObject object);

    @POST(APIClient.APPEND_URL + "updateRiderLocation.php")
    Call<JsonObject> updateRiderLocation(@Body JsonObject object);

    @Multipart
    @POST(APIClient.APPEND_URL + "rechargeDeliveryBoy.php")
    Call<JsonObject> updateRecharge(
            @Part("rider_id") RequestBody riderId,
            @Part("amount") RequestBody amount,
            @Part MultipartBody.Part img
    );


    @POST(APIClient.APPEND_URL + "baseAmountDeliveryboy.php")
    Call<JsonObject> updateBaseAmount(@Body JsonObject object);

    @POST(APIClient.APPEND_URL + "getRechargeDeliveryBoy.php")
    Call<JsonObject> getRecharge(@Body JsonObject object);

    @POST(APIClient.APPEND_URL + "getBaseAmountDeliveryboy.php")
    Call<JsonObject> getBaseAmount(@Body JsonObject object);

    @POST(APIClient.APPEND_URL + "cash.php")
    Call<JsonObject> cashRegister(@Body JsonObject object);

    @POST(APIClient.APPEND_URL + "denominations.php")
    Call<JsonObject> getDenominations(@Body JsonObject object);

    @POST(APIClient.APPEND_URL + "earnings.php")
    Call<JsonObject> getEarnings(@Body JsonObject object);

    @POST(APIClient.APPEND_URL + "rider_compliance.php")
    Call<JsonObject> riderCompliance(@Body JsonObject object);

    @Multipart
    @POST(APIClient.APPEND_URL + "rider_compliance.php")
    Call<JsonObject> riderComplianceUpload(
            @Part("rid") RequestBody riderId,
            @Part("action") RequestBody action,
            @Part("doc_type") RequestBody docType,
            @Part MultipartBody.Part file
    );

}
