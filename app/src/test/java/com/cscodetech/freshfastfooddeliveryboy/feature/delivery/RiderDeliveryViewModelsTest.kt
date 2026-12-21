package com.cscodetech.freshfastfooddeliveryboy.feature.delivery

import com.cscodetech.freshfastfooddeliveryboy.core.network.ApiEnvironment
import com.cscodetech.freshfastfooddeliveryboy.core.result.AppResult
import com.cscodetech.freshfastfooddeliveryboy.core.result.ErrorKind
import com.cscodetech.freshfastfooddeliveryboy.model.RestResponse
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RiderDeliveryViewModelsTest {

    private fun rest(result: String, msg: String): RestResponse =
        Gson().fromJson("""{"Result":"$result","ResponseMsg":"$msg"}""", RestResponse::class.java)

    private inner class FakeDeliveryRepo(
        private val completeResult: AppResult<RestResponse> = AppResult.Success(rest("true", "Entregado"))
    ) : RiderDeliveryRepository {
        override suspend fun getPaymentMethods() = AppResult.Success(
            listOf(PaymentMethodOption("Efectivo", "Efectivo"), PaymentMethodOption("Transferencia", "Transferencia"))
        )
        override suspend fun getDenominations(riderId: String) = AppResult.Success(
            listOf(CashDenomination("1", 50000L, "$50.000"), CashDenomination("2", 10000L, "$10.000"))
        )
        override suspend fun completeOrder(
            riderId: String,
            orderId: String,
            signatureBase64: String,
            collectPayment: Boolean,
            collectedMethod: String?,
            collectedAmount: String?
        ) = completeResult
    }

    @Test
    fun collectPayment_cashLessThanTotal_blocksAndShowsError() {
        val vm = CollectPaymentViewModel(FakeDeliveryRepo(), Dispatchers.Unconfined)
        vm.init("8001", "22500")
        vm.continueFromMethod("Seleccione método")
        assertEquals(CollectStep.CASH_AMOUNT, vm.uiState.value.step)

        vm.onReceivedAmountChange("10000")
        vm.continueFromCash("Ingrese valor", "Valor menor al total")
        assertEquals("Valor menor al total", vm.uiState.value.bannerError)
        assertNull(vm.uiState.value.readyForSignature)

        // Add $50.000 bill -> change = 27500
        vm.adjustDenomination(50000L, +1)
        assertEquals(27500.0, vm.uiState.value.changeAmount, 0.01)
        vm.continueFromCash("Ingrese valor", "Valor menor al total")
        assertEquals("Efectivo" to "50000", vm.uiState.value.readyForSignature)
    }

    @Test
    fun signature_emptySignatureRejected_andOfflineFailureDoesNotMarkComplete() {
        val vm = SignatureViewModel(
            FakeDeliveryRepo(AppResult.Error("Sin conexión", ErrorKind.NETWORK)),
            Dispatchers.Unconfined
        )
        vm.submitDelivery("8001", "7001", "", true, "Efectivo", "22500", "Firma requerida")
        assertEquals("Firma requerida", vm.uiState.value.bannerError)

        vm.submitDelivery("8001", "7001", "synthetic-base64", true, "Efectivo", "22500", "Firma requerida")
        assertEquals("Sin conexión", vm.uiState.value.bannerError)
        assertNull(vm.uiState.value.completedMessage)
    }

    @Test
    fun apiEnvironment_blocksProductionInDebugLabGuardrail() {
        assertEquals(ApiEnvironment.MOCK_LAB, ApiEnvironment.resolve("http://127.0.0.1:18080/", true))
        assertEquals(ApiEnvironment.INTEGRATED_LAB, ApiEnvironment.resolve("http://127.0.0.1:3000/", true))
        assertEquals(ApiEnvironment.PRODUCTION, ApiEnvironment.resolve("https://api.chasqui.example/", false))

        var blocked = false
        try {
            ApiEnvironment.assertLabSafe("https://delivery-prod.example/", isDebug = true)
        } catch (_: IllegalStateException) {
            blocked = true
        }
        assertTrue(blocked)
    }
}
