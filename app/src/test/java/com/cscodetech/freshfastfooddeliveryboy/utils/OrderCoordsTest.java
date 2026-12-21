package com.cscodetech.freshfastfooddeliveryboy.utils;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class OrderCoordsTest {

    @Test
    public void rejectsMissingOrZeroCoords() {
        assertFalse(OrderCoords.usable(null, -74.0));
        assertFalse(OrderCoords.usable(4.6, null));
        assertFalse(OrderCoords.usable(0.0, 0.0));
        assertTrue(OrderCoords.usable(4.6097, -74.0817));
    }

    @Test
    public void liveStatusesAreAssignedAndProcessing() {
        assertTrue(OrderCoords.isLiveStatus("asignado"));
        assertTrue(OrderCoords.isLiveStatus("assigned"));
        assertTrue(OrderCoords.isLiveStatus("processing"));
        assertFalse(OrderCoords.isLiveStatus("pending"));
        assertFalse(OrderCoords.isLiveStatus("completed"));
        assertFalse(OrderCoords.isLiveStatus("cancelled"));
    }

    @Test
    public void trackScreenOpensForInProgressOrders() {
        assertTrue(OrderCoords.canTrack("pending"));
        assertTrue(OrderCoords.canTrack("asignado"));
        assertTrue(OrderCoords.canTrack("processing"));
        assertFalse(OrderCoords.canTrack("completed"));
        assertFalse(OrderCoords.canTrack("cancelled"));
    }
}
