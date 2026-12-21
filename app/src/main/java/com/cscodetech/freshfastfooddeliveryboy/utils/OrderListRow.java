package com.cscodetech.freshfastfooddeliveryboy.utils;

import com.cscodetech.freshfastfooddeliveryboy.model.PendingOrderItem;

public final class OrderListRow {

    public static final int TYPE_HEADER = 0;
    public static final int TYPE_ORDER = 1;

    public final int type;
    public final String dayKey;
    public final PendingOrderItem order;

    private OrderListRow(int type, String dayKey, PendingOrderItem order) {
        this.type = type;
        this.dayKey = dayKey;
        this.order = order;
    }

    public static OrderListRow header(String dayKey) {
        return new OrderListRow(TYPE_HEADER, dayKey, null);
    }

    public static OrderListRow order(PendingOrderItem order) {
        return new OrderListRow(TYPE_ORDER, null, order);
    }
}
