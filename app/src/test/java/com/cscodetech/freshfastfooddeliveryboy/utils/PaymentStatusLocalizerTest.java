package com.cscodetech.freshfastfooddeliveryboy.utils;

import com.cscodetech.freshfastfooddeliveryboy.R;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class PaymentStatusLocalizerTest {

    @Test
    public void mapsEachPaymentStatusToItsOwnTint() {
        assertEquals(R.drawable.bg_chip_pending, PaymentStatusLocalizer.tagBackgroundRes("pending"));
        assertEquals(R.drawable.bg_chip_delivered, PaymentStatusLocalizer.tagBackgroundRes("paid"));
        assertEquals(R.drawable.bg_timeline_cancelled, PaymentStatusLocalizer.tagBackgroundRes("failed"));
        assertEquals(R.drawable.bg_chip_cod, PaymentStatusLocalizer.tagBackgroundRes("refunded"));
    }

    @Test
    public void paymentAliasesUseTheSameTagAsCanonicalStatus() {
        assertEquals(R.color.colorGreen, PaymentStatusLocalizer.tagForegroundRes("pagado"));
        assertEquals(R.color.colorred, PaymentStatusLocalizer.tagForegroundRes("fallido"));
        assertEquals(R.color.colorperpul, PaymentStatusLocalizer.tagForegroundRes("reembolsado"));
        assertEquals(R.color.colorAmber, PaymentStatusLocalizer.tagForegroundRes(""));
    }
}
