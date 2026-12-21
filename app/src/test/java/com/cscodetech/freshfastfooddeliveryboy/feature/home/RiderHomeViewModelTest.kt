package com.cscodetech.freshfastfooddeliveryboy.feature.home

import com.cscodetech.freshfastfooddeliveryboy.core.result.AppResult
import com.cscodetech.freshfastfooddeliveryboy.core.result.ErrorKind
import com.cscodetech.freshfastfooddeliveryboy.model.CityD
import com.cscodetech.freshfastfooddeliveryboy.model.Neighborhood
import com.cscodetech.freshfastfooddeliveryboy.model.NotiItem
import com.cscodetech.freshfastfooddeliveryboy.model.Ostatus
import com.cscodetech.freshfastfooddeliveryboy.model.PendingOrder
import com.cscodetech.freshfastfooddeliveryboy.model.RestResponse
import com.cscodetech.freshfastfooddeliveryboy.retrofit.AppGson
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RiderHomeViewModelTest {

    private fun samplePendingOrder(): PendingOrder {
        val json = """
            {
              "ResponseCode": "200",
              "Result": "true",
              "ResponseMsg": "OK",
              "order_data": [
                { "orderid": "7001", "status": "Pending", "odate": "2026-12-17", "total": "24500", "p_method_name": "Efectivo" }
              ],
              "has_more": false,
              "next_offset": 1
            }
        """.trimIndent()
        return AppGson.get().fromJson(json, PendingOrder::class.java)
    }

    private inner class FakeHomeRepo : RiderHomeRepository {
        override suspend fun getPendingOrders(riderId: String, limit: Int, offset: Int) = AppResult.Success(samplePendingOrder())
        override suspend fun getDeliveredOrders(riderId: String, limit: Int, offset: Int) = AppResult.Success(samplePendingOrder())
        override suspend fun getNotifications(riderId: String) = AppResult.Success(emptyList<NotiItem>())
        override suspend fun getOrderStats(riderId: String) = AppResult.Error("unused", ErrorKind.UNKNOWN)
        override suspend fun updateAvailabilityStatus(riderId: String, status: String) =
            AppResult.Success(AppGson.get().fromJson("""{"Result":"true","ResponseMsg":"OK"}""", RestResponse::class.java))
        override suspend fun getCities() = AppResult.Success(emptyList<CityD>())
        override suspend fun getNeighborhoods(cityId: String) = AppResult.Success(emptyList<Neighborhood>())
        override suspend fun updateRiderLocation(riderId: String, neighborhoodId: Long, latitude: Double, longitude: Double) =
            AppResult.Success(AppGson.get().fromJson("""{"Result":"true","ResponseMsg":"OK"}""", RestResponse::class.java))
    }

    @Test
    fun initSession_availableStartsPending_unavailableStartsDelivered() {
        val vm1 = RiderHomeViewModel(FakeHomeRepo(), Dispatchers.Unconfined)
        vm1.initSession("8001", "Rider", "r@lab", "300", true, "", "1", true, "approved", "")
        assertEquals(RiderHomeTab.PENDING, vm1.uiState.value.selectedTab)

        val vm2 = RiderHomeViewModel(FakeHomeRepo(), Dispatchers.Unconfined)
        vm2.initSession("8001", "Rider", "r@lab", "300", false, "", "1", true, "approved", "")
        assertEquals(RiderHomeTab.DELIVERED, vm2.uiState.value.selectedTab)
    }

    @Test
    fun loadPendingOrders_populatesOrdersWithOrderId7001() {
        val vm = RiderHomeViewModel(FakeHomeRepo(), Dispatchers.Unconfined)
        vm.initSession("8001", "Rider", "r@lab", "300", true, "", "1", true, "approved", "")
        vm.loadPendingOrders(reset = true)
        assertEquals(1, vm.uiState.value.pendingOrders.size)
        assertEquals("7001", vm.uiState.value.pendingOrders.first().orderid)
    }

    @Test
    fun toggleAvailability_offlineClearsPendingOrders() {
        val vm = RiderHomeViewModel(FakeHomeRepo(), Dispatchers.Unconfined)
        vm.initSession("8001", "Rider", "r@lab", "300", true, "", "1", true, "approved", "")
        vm.loadPendingOrders(reset = true)
        assertEquals(1, vm.uiState.value.pendingOrders.size)

        var ok = false
        vm.toggleAvailability(false) { success, _ -> ok = success }
        assertTrue(ok)
        assertFalse(vm.uiState.value.isAvailable)
        assertTrue(vm.uiState.value.pendingOrders.isEmpty())
    }
}
