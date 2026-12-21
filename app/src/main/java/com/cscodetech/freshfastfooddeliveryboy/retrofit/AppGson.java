package com.cscodetech.freshfastfooddeliveryboy.retrofit;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

public final class AppGson {

    private static final Gson INSTANCE = new GsonBuilder()
            .registerTypeAdapter(String.class, new StringOrNumberAdapter())
            .create();

    private AppGson() {
    }

    public static Gson get() {
        return INSTANCE;
    }
}
