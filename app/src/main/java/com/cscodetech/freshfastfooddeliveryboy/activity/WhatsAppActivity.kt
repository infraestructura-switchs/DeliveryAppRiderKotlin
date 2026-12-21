package com.cscodetech.freshfastfooddeliveryboy.activity

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import com.cscodetech.freshfastfooddeliveryboy.R
import com.cscodetech.freshfastfooddeliveryboy.utils.AppFeedback

class WhatsAppActivity : LocaleAwareActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        openWhatsAppWithNumber("+573172116796")
        finish()
    }

    private fun openWhatsAppWithNumber(phoneNumber: String) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("whatsapp://send?phone=$phoneNumber"))
            startActivity(intent)
        } catch (e: Exception) {
            AppFeedback.show(this, R.string.whatsapp_not_installed)
        }
    }
}
