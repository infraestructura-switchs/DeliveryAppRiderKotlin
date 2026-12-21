package com.cscodetech.freshfastfooddeliveryboy;

import android.os.Bundle;

import com.cscodetech.freshfastfooddeliveryboy.activity.LocaleAwareActivity;

public class MainActivity extends LocaleAwareActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
    }
}
