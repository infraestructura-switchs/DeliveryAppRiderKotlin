package com.cscodetech.freshfastfooddeliveryboy.utils;

import android.app.ProgressDialog;
import android.content.Context;

import com.cscodetech.freshfastfooddeliveryboy.R;

public class CustPrograssbar {

    ProgressDialog progressDialog;

    public void PrograssCreate(Context context) {
        try {
            if (progressDialog != null && progressDialog.isShowing()) {
                return;
            } else {
                progressDialog = new ProgressDialog(context);
                progressDialog.setMessage(context.getString(R.string.progress_loading));
                progressDialog.show();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void ClosePrograssBar() {
        if (progressDialog != null) {
            try {
                progressDialog.cancel();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

    }
}
