package com.cscodetech.freshfastfooddeliveryboy

import com.cscodetech.freshfastfooddeliveryboy.core.result.AppResult
import com.cscodetech.freshfastfooddeliveryboy.feature.cash.CashMovementItem
import com.cscodetech.freshfastfooddeliveryboy.feature.cash.CashMovementsSnapshot
import com.cscodetech.freshfastfooddeliveryboy.feature.cash.CashOrdersSnapshot
import com.cscodetech.freshfastfooddeliveryboy.feature.cash.CashReportSnapshot
import com.cscodetech.freshfastfooddeliveryboy.feature.cash.DenominationOption
import com.cscodetech.freshfastfooddeliveryboy.feature.cash.RechargePage
import com.cscodetech.freshfastfooddeliveryboy.feature.cash.RechargeRecord
import com.cscodetech.freshfastfooddeliveryboy.feature.cash.RiderCashOperationsRepository
import com.cscodetech.freshfastfooddeliveryboy.feature.compliance.ComplianceDraftPayload
import com.cscodetech.freshfastfooddeliveryboy.feature.compliance.RiderComplianceUiState
import com.cscodetech.freshfastfooddeliveryboy.feature.profile.RemoteRiderProfileRepository
import com.cscodetech.freshfastfooddeliveryboy.feature.profile.RiderProfileUiState
import com.cscodetech.freshfastfooddeliveryboy.feature.profile.RiderProfileViewModel
import com.cscodetech.freshfastfooddeliveryboy.model.NotiItem
import com.google.gson.JsonObject
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RiderWave4ViewModelsTest {

    private class FakeCashOpsRepo : RiderCashOperationsRepository {
        var handoverCalls = 0
        var lastHandoverStatus = ""
        override suspend fun fetchCashOrders(riderId: String) = AppResult.Success(CashOrdersSnapshot(hasShift = true))
        override suspend fun fetchCashMovements(riderId: String) = AppResult.Success(
            CashMovementsSnapshot(
                movements = listOf(
                    CashMovementItem("m1", "cash_sale", "101", "25000", "", "2026-04-16", "held")
                )
            )
        )
        override suspend fun updateHandover(riderId: String, transactionId: String, handoverStatus: String): AppResult<CashMovementsSnapshot> {
            handoverCalls++
            lastHandoverStatus = handoverStatus
            return AppResult.Success(
                CashMovementsSnapshot(
                    movements = listOf(
                        CashMovementItem(transactionId, "cash_sale", "101", "25000", "", "2026-04-16", handoverStatus)
                    ),
                    responseMessage = "Actualizado"
                )
            )
        }
        override suspend fun fetchCashReport(riderId: String, from: String, to: String) = AppResult.Success(
            CashReportSnapshot(from, to, "1", "3", "50000", "75000", "12000", "125000", "25000", "50000", "100000", "75000", "25000", emptyList())
        )
        override suspend fun fetchBaseAmount(riderId: String) = AppResult.Success("50000")
        override suspend fun updateBaseAmount(riderId: String, amount: String, counts: JsonObject?) = AppResult.Success("OK")
        override suspend fun fetchDenominations(riderId: String) = AppResult.Success(
            listOf(DenominationOption("d1", 20000.0, "20.000"), DenominationOption("d2", 5000.0, "5.000"))
        )
        override suspend fun fetchRecharges(riderId: String, limit: Int, offset: Int, days: Int?) = AppResult.Success(
            RechargePage("15000", listOf(RechargeRecord("10000", "approved", "2026-04-16")), hasMore = false, nextOffset = limit)
        )
        override suspend fun submitRecharge(riderId: String, amount: String, jpegBytes: ByteArray) = AppResult.Success("Recarga registrada")
    }

    @Test
    fun cashOps_baseAmountAndDenominationsContract() = runBlocking {
        val repo = FakeCashOpsRepo()
        val base = repo.fetchBaseAmount("r1") as AppResult.Success
        val denoms = repo.fetchDenominations("r1") as AppResult.Success
        assertEquals("50000", base.data)
        assertEquals(2, denoms.data.size)
        val total = 2 * denoms.data[0].value + 1 * denoms.data[1].value
        assertEquals(45000.0, total, 0.01)

        val saveRes = repo.updateBaseAmount("r1", "45000", null)
        assertTrue(saveRes is AppResult.Success)
    }

    @Test
    fun cashOps_movementsHandoverTransition() = runBlocking {
        val repo = FakeCashOpsRepo()
        val initial = (repo.fetchCashMovements("r1") as AppResult.Success).data.movements.first()
        assertTrue(initial.isCashSale)
        assertFalse(initial.isDelivered)

        val updated = (repo.updateHandover("r1", initial.id, "delivered") as AppResult.Success).data.movements.first()
        assertEquals(1, repo.handoverCalls)
        assertEquals("delivered", repo.lastHandoverStatus)
        assertTrue(updated.isDelivered)
    }

    @Test
    fun cashOps_rechargesAndReportContract() = runBlocking {
        val repo = FakeCashOpsRepo()
        val page = (repo.fetchRecharges("r1", 20, 0, 15) as AppResult.Success).data
        assertEquals("15000", page.balance)
        assertEquals(1, page.recharges.size)

        val report = (repo.fetchCashReport("r1", "2026-04-01", "2026-04-16") as AppResult.Success).data
        assertEquals("100000", report.onHand)
        assertEquals("3", report.ordersCount)
    }

    @Test
    fun compliance_checklistComputesRequiredFields() {
        val incomplete = RiderComplianceUiState(
            hasLicense = true,
            licenseNumber = "",
            vehiclePlate = "ABC12D",
            vehicleBrand = "Honda",
            hasMandatoryInsurance = true,
            insuranceExpiry = "2026-12-31",
            licenseDocUrl = "/uploads/lic.jpg"
        )
        assertFalse(incomplete.isLicenseCheckOk)
        assertTrue(incomplete.isVehicleCheckOk)
        assertTrue(incomplete.isInsuranceCheckOk)
        assertTrue(incomplete.isLicenseDocOk)
        assertFalse(incomplete.isOwnershipDocOk)

        val complete = incomplete.copy(licenseNumber = "10203040", ownershipDocUrl = "/uploads/own.jpg", insuranceDocUrl = "/uploads/soat.jpg")
        assertTrue(complete.isLicenseCheckOk)
        assertTrue(complete.isOwnershipDocOk)
        assertTrue(complete.isInsuranceDocOk)
    }

    @Test
    fun profileValidation_rejectsPendingIdAndInactiveAreas() {
        assertFalse(RemoteRiderProfileRepository.isAreaActive("Inactivo"))
        assertFalse(RemoteRiderProfileRepository.isAreaActive("0"))
        assertTrue(RemoteRiderProfileRepository.isAreaActive(""))
        assertTrue(RiderProfileViewModel.isEmailValid("rider@chasqui.test"))
        assertFalse(RiderProfileViewModel.isEmailValid("invalido"))

        val invalid = RiderProfileUiState(
            name = "Rider Demo",
            address = "Cra 1 # 2-3",
            email = "rider@chasqui.test",
            mobile = "3001234567",
            selectedCityId = "1",
            selectedAreaId = "2",
            selectedIdDocId = "1",
            identificationNumber = "PENDIENTE-123"
        )
        assertNotNull(RiderProfileViewModel.validate(invalid))

        val valid = invalid.copy(identificationNumber = "1020304050")
        assertNull(RiderProfileViewModel.validate(valid))
    }

    @Test
    fun notifications_supportsOptionalImageUrlAndIconUrl() {
        val item = NotiItem().apply {
            id = "n1"
            msg = "Nuevo pedido asignado"
            imageUrl = "https://lab.local/promo.png"
            iconUrl = "https://lab.local/icon.png"
        }
        assertEquals("https://lab.local/promo.png", item.imageUrl)
        assertEquals("https://lab.local/icon.png", item.iconUrl)
    }
}
