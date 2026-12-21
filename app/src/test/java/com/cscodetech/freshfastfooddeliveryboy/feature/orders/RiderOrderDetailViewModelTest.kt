package com.cscodetech.freshfastfooddeliveryboy.feature.orders

import com.cscodetech.freshfastfooddeliveryboy.core.result.AppResult
import com.cscodetech.freshfastfooddeliveryboy.core.result.ErrorKind
import com.cscodetech.freshfastfooddeliveryboy.model.RestResponse
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RiderOrderDetailViewModelTest {

    private fun rest(result: String, msg: String): RestResponse =
        Gson().fromJson("""{"Result":"$result","ResponseMsg":"$msg"}""", RestResponse::class.java)

    private inner class FakeOrderRepo(
        private val updateResult: AppResult<RestResponse> = AppResult.Success(rest("true", "OK"))
    ) : RiderOrderRepository {
        override suspend fun getOrderTimeline(riderId: String, orderId: String) = AppResult.Success(
            listOf(OrderTimelineStep("pending", "Pendiente", true, "2026-12-18 09:00"))
        )
        override suspend fun getOrderIssues(riderId: String, lang: String) =
            AppResult.Success(listOf("Cliente ausente", "Dirección incorrecta"))
        override suspend fun updateOrderStatus(riderId: String, orderId: String, status: String) = updateResult
        override suspend fun cancelOrderWithIssue(riderId: String, orderId: String, comment: String) = updateResult
    }

    @Test
    fun acceptOrder_transitionsToProcessingAndEmitsAccepted() {
        val vm = RiderOrderDetailViewModel(FakeOrderRepo(), Dispatchers.Unconfined)
        vm.init("pending", listOf("Otro"))
        vm.acceptOrder("8001", "7001")

        assertEquals("processing", vm.uiState.value.orderStatus)
        assertTrue(vm.uiState.value.effect is RiderOrderDetailEffect.Accepted)
        assertEquals(1, vm.uiState.value.timeline.size)
    }

    @Test
    fun reportIssue_emitsClosedCancel() {
        val vm = RiderOrderDetailViewModel(FakeOrderRepo(), Dispatchers.Unconfined)
        vm.init("processing", listOf("Cliente ausente"))
        vm.reportIssueAndCancel("8001", "7001", "Cliente ausente")

        val eff = vm.uiState.value.effect as? RiderOrderDetailEffect.Closed
        assertEquals("cancel", eff?.action)
    }

    @Test
    fun rejectOrder_onNetworkError_surfacesBannerError() {
        val vm = RiderOrderDetailViewModel(
            FakeOrderRepo(AppResult.Error("Sin conexión", ErrorKind.NETWORK)),
            Dispatchers.Unconfined
        )
        vm.init("pending", emptyList())
        vm.rejectOrder("8001", "7001")

        assertEquals("Sin conexión", vm.uiState.value.bannerError)
    }
}
