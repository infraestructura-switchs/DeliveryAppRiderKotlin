package com.cscodetech.freshfastfooddeliveryboy.retrofit;

import com.google.gson.annotations.SerializedName;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class AppGsonTest {

    static class OrderScalars {
        @SerializedName("product_qty")
        String qty;
        @SerializedName("discount")
        String discount;
        @SerializedName("d_charge")
        String charge;
        @SerializedName("orderid")
        String orderid;
    }

    @Test
    public void parsesUnquotedNumbersFromOrderApis() {
        String json = "{\"product_qty\":2,\"discount\":0,\"d_charge\":5.5,\"orderid\":255}";
        OrderScalars row = AppGson.get().fromJson(json, OrderScalars.class);
        assertEquals("2", row.qty);
        assertEquals("0", row.discount);
        assertEquals("5.5", row.charge);
        assertEquals("255", row.orderid);
    }

    @Test
    public void parsesQuotedStringsFromLegacyApis() {
        String json = "{\"product_qty\":\"2\",\"discount\":\"0\",\"d_charge\":\"5.50\",\"orderid\":\"255\"}";
        OrderScalars row = AppGson.get().fromJson(json, OrderScalars.class);
        assertEquals("2", row.qty);
        assertEquals("0", row.discount);
        assertEquals("5.50", row.charge);
        assertEquals("255", row.orderid);
    }

    @Test
    public void parsesNullStringAsNull() {
        String json = "{\"product_qty\":null}";
        OrderScalars row = AppGson.get().fromJson(json, OrderScalars.class);
        assertNull(row.qty);
    }
}
