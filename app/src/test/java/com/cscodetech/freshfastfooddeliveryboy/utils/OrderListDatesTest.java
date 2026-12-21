package com.cscodetech.freshfastfooddeliveryboy.utils;

import com.cscodetech.freshfastfooddeliveryboy.model.PendingOrderItem;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;

public class OrderListDatesTest {

    @Test
    public void listDayKey_prefersDeliveryDate() {
        PendingOrderItem order = new PendingOrderItem();
        order.setDdate("02-09-2026");
        order.setOdate("2026-08-31");
        assertEquals("2026-09-02", OrderListDates.listDayKey(order));
        order.setDdate("");
        assertEquals("2026-08-31", OrderListDates.listDayKey(order));
    }

    @Test
    public void filter_byDayKeepsOtherOrdersOut() {
        PendingOrderItem today = new PendingOrderItem();
        today.setOrderid("1");
        today.setOdate("2026-09-01");
        today.setStatus("pending");
        PendingOrderItem other = new PendingOrderItem();
        other.setOrderid("2");
        other.setOdate("2026-08-30");
        other.setStatus("pending");
        List<PendingOrderItem> filtered = OrderListDates.filter(Arrays.asList(today, other), "2026-09-01", null);
        assertEquals(1, filtered.size());
        assertEquals("1", filtered.get(0).getOrderid());
    }
}
