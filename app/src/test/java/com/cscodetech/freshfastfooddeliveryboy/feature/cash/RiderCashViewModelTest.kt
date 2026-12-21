package com.cscodetech.freshfastfooddeliveryboy.feature.cash

import com.cscodetech.freshfastfooddeliveryboy.core.result.AppResult
import com.cscodetech.freshfastfooddeliveryboy.core.result.ErrorKind
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RiderCashViewModelTest {

    private class FakeCashRepo : RiderCashRepository {
        override suspend fun fetchStatus(riderId: String) = AppResult.Success(
            CashSessionSnapshot(hasOpenSession = true, openingFloat = "50000", receivedCash = "22500", expectedCash = "72500")
        )
        override suspend fun openSession(riderId: String, openingFloat: String) = AppResult.Success(
            CashSessionSnapshot(hasOpenSession = true, openingFloat = openingFloat, expectedCash = openingFloat, responseMessage = "Caja abierta")
        )
        override suspend fun closeSession(riderId: String, countedCash: String, note: String) = AppResult.Success(
            CashSessionSnapshot(hasOpenSession = false, responseMessage = "Caja cerrada")
        )
    }

    @Test
    fun loadStatusAndCloseValidation_preservesBackendValues() {
        val vm = RiderCashViewModel(FakeCashRepo(), Dispatchers.Unconfined)
        vm.loadStatus("8001")
        assertTrue(vm.uiState.value.snapshot.hasOpenSession)
        assertEquals("72500", vm.uiState.value.snapshot.expectedCash)

        // Blank counted cash blocked
        vm.closeCash("8001", "Ingresa el conteo")
        assertEquals("Ingresa el conteo", vm.uiState.value.bannerError)

        // Valid counted cash closes session
        vm.onCountedCashChange("72500")
        vm.closeCash("8001", "Ingresa el conteo")
        assertFalse(vm.uiState.value.snapshot.hasOpenSession)
        assertEquals("Caja cerrada", vm.uiState.value.feedbackMessage)
    }

    @Test
    fun loadStatus_onNetworkFailure_surfacesError() {
        val vm = RiderCashViewModel(
            object : RiderCashRepository {
                override suspend fun fetchStatus(riderId: String) = AppResult.Error("Sin conexión", ErrorKind.NETWORK)
                override suspend fun openSession(riderId: String, openingFloat: String) = AppResult.Error("Sin conexión", ErrorKind.NETWORK)
                override suspend fun closeSession(riderId: String, countedCash: String, note: String) = AppResult.Error("Sin conexión", ErrorKind.NETWORK)
            },
            Dispatchers.Unconfined
        )
        vm.loadStatus("8001")
        assertEquals("Sin conexión", vm.uiState.value.bannerError)
    }
}
