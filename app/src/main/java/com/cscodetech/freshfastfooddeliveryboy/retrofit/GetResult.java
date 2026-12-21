package com.cscodetech.freshfastfooddeliveryboy.retrofit;

import com.cscodetech.freshfastfooddeliveryboy.utils.AppFeedback;

import android.util.Log;

import com.cscodetech.freshfastfooddeliveryboy.MyApplication;
import com.cscodetech.freshfastfooddeliveryboy.R;
import com.cscodetech.freshfastfooddeliveryboy.utils.AppStrings;
import com.cscodetech.freshfastfooddeliveryboy.utils.Utiles;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class GetResult {
    public static MyListener myListener;
    public static String lastError = null;

    public void callForLogin(Call<JsonObject> call, String callno) {
        lastError = null;

        if (!Utiles.internetChack()) {
            lastError = AppStrings.orFallback(null, R.string.error_no_internet,
                    "No internet connection. Check Wi‑Fi or mobile data.");
            if (MyApplication.mContext != null) {
                AppFeedback.show(MyApplication.mContext, lastError);
            }
            notifyCallback(null, callno);
            return;
        }

        call.enqueue(new Callback<JsonObject>() {
            @Override
            public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                if (com.cscodetech.freshfastfooddeliveryboy.BuildConfig.DEBUG) {
                    Log.d("GetResult", "code=" + response.code() + " callno=" + callno);
                }

                if (response.body() != null) {
                    notifyCallback(response.body(), callno);
                    return;
                }

                JsonObject fromError = parseErrorBody(response.errorBody());
                if (fromError != null) {
                    notifyCallback(fromError, callno);
                    return;
                }

                lastError = AppStrings.get(R.string.error_server_empty, response.code());
                if (lastError == null || lastError.isEmpty()) {
                    lastError = "Server responded " + response.code() + " with no data.";
                }
                Log.e("GetResult", lastError);
                notifyCallback(null, callno);
            }

            @Override
            public void onFailure(Call<JsonObject> call, Throwable t) {
                lastError = ApiErrorMapper.mapFailure(t);
                Log.e("GetResult", "onFailure: " + lastError, t);
                notifyCallback(null, callno);
            }
        });
    }

    private static void notifyCallback(JsonObject result, String callno) {
        if (myListener != null) {
            myListener.callback(result, callno);
        }
    }

    private static JsonObject parseErrorBody(ResponseBody errorBody) {
        if (errorBody == null) {
            return null;
        }
        try {
            String raw = errorBody.string();
            if (raw == null || raw.trim().isEmpty()) {
                return null;
            }
            return JsonParser.parseString(raw).getAsJsonObject();
        } catch (Exception e) {
            Log.e("GetResult", "parseErrorBody", e);
            return null;
        }
    }

    public interface MyListener {
        void callback(JsonObject result, String callNo);
    }

    public void setMyListener(MyListener listener) {
        myListener = listener;
    }
}
