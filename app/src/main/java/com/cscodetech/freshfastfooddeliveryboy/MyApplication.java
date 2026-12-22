package com.cscodetech.freshfastfooddeliveryboy;

import android.app.Application;
import android.content.Context;
import android.content.res.Configuration;

import com.cscodetech.freshfastfooddeliveryboy.utils.LocaleHelper;
import com.google.firebase.FirebaseApp;


public class MyApplication extends Application {
    public static Context mContext;

    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(LocaleHelper.wrap(base));
    }

    @Override
    public void onCreate() {
        super.onCreate();
        LocaleHelper.followSystemLocales();
        com.cscodetech.freshfastfooddeliveryboy.core.network.ApiEnvironment.Companion.lockForProcess(
                com.cscodetech.freshfastfooddeliveryboy.retrofit.APIClient.baseUrl,
                BuildConfig.DEBUG
        );
        FirebaseApp.initializeApp(this);
        mContext = LocaleHelper.wrap(this);
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        mContext = LocaleHelper.wrap(this);
    }
}
