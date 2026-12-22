package com.cscodetech.freshfastfooddeliveryboy

import com.cscodetech.freshfastfooddeliveryboy.core.format.ChasquiFormatters
import com.cscodetech.freshfastfooddeliveryboy.core.network.NestJsRiderJsonParsers
import com.google.gson.JsonParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Deterministic JVM regression tests for M02 Oleada 2 — App Domiciliario:
 * - M02-A06 (CON-03): all 6 exact NestJS JSON incompatibilities + malformed payload safety.
 * - M02-A09..A11: es-CO COP currency and ISO-8601 date formatting.
 */
class M02Oleada2RiderTest {

    @Test
    fun con03_1_parseCashOrders_readsRootOrdersAndCountFromNestJs() {
        val raw = JsonParser.parseString(
            """
            {
              "orders_count": 2,
              "rider_pct": 80,
              "recharge_balance": 15000,
              "orders": [
                {"order_id": "20", "rider_amount": "3200", "delivery_fee": "4000", "completed_at": "2026-04-12T16:00:00Z"},
                {"order_id": "21", "rider_amount": "4000", "delivery_fee": "5000", "completed_at": "2026-04-12T17:15:00Z"}
              ]
            }
            """.trimIndent()
        ).asJsonObject

        val snap = NestJsRiderJsonParsers.parseCashOrders(raw)
        assertTrue(snap.hasShift)
        assertEquals("2", snap.ordersCount)
        assertEquals("80", snap.riderPct)
        assertEquals("15000", snap.rechargeBalance)
        assertEquals(2, snap.orders.size)
        assertEquals("20", snap.orders[0].orderId)
        assertEquals("3200", snap.orders[0].riderAmount)
    }

    @Test
    fun con03_2_parseCashReport_readsFlatRootObjectFromNestJs() {
        val raw = JsonParser.parseString(
            """
            {
              "from": "2026-04-01",
              "to": "2026-04-12",
              "sessions_count": 3,
              "orders_count": 14,
              "opening_float": 50000,
              "received_total": 180000,
              "earned_total": 42000,
              "expected_cash": 230000,
              "cash_delivered": 100000,
              "cash_held": 80000,
              "balance_on_hand": 130000,
              "total_in": 180000,
              "total_out": 100000
            }
            """.trimIndent()
        ).asJsonObject

        val report = NestJsRiderJsonParsers.parseCashReport(raw, "2026-04-01", "2026-04-12")
        assertEquals("3", report.sessionsCount)
        assertEquals("14", report.ordersCount)
        assertEquals("50000", report.openingFloat)
        assertEquals("180000", report.receivedTotal)
        assertEquals("42000", report.earnedTotal)
        assertEquals("130000", report.onHand)
    }

    @Test
    fun con03_3_parseOrderIssues_readsLocalizedTitleEsAndTitleEn() {
        val raw = JsonParser.parseString(
            """
            [
              {"id": 1, "title_es": "Cliente no responde", "title_en": "Customer unreachable"},
              {"id": 2, "title_es": "Dirección incorrecta", "title_en": "Wrong address"}
            ]
            """.trimIndent()
        )
        val esList = NestJsRiderJsonParsers.parseOrderIssues(raw, "es")
        assertEquals(listOf("Cliente no responde", "Dirección incorrecta"), esList)

        val enList = NestJsRiderJsonParsers.parseOrderIssues(raw, "en")
        assertEquals(listOf("Customer unreachable", "Wrong address"), enList)
    }

    @Test
    fun con03_4_isValidHandoverAck_requiresIdAndStatus() {
        val valid = JsonParser.parseString("""{"id": 77, "status": "delivered"}""").asJsonObject
        val invalid = JsonParser.parseString("""{"ok": true}""").asJsonObject
        assertTrue(NestJsRiderJsonParsers.isValidHandoverAck(valid))
        assertFalse(NestJsRiderJsonParsers.isValidHandoverAck(invalid))
        assertFalse(NestJsRiderJsonParsers.isValidHandoverAck(null))
    }

    @Test
    fun con03_5_parseRecharges_readsRechargesHasMoreFromNestJsLedger() {
        val raw = JsonParser.parseString(
            """
            {
              "balance": 25000,
              "recharges_has_more": true,
              "next_offset": 20,
              "recharges": [
                {"amount": 10000, "status": "approved", "reload_date": "2026-04-10"}
              ]
            }
            """.trimIndent()
        ).asJsonObject

        val page = NestJsRiderJsonParsers.parseRecharges(raw, offset = 0, limit = 20)
        assertEquals("25000", page.balance)
        assertTrue(page.hasMore)
        assertEquals(20, page.nextOffset)
        assertEquals(1, page.recharges.size)
        assertEquals("10000", page.recharges[0].amount)
    }

    @Test
    fun con03_6_parseCashStatus_doesNotClassifyPendingApprovalOrClosedAsOpen() {
        val pendingCash = JsonParser.parseString(
            """{"session": {"id": 9, "status": "pending_approval", "opened_at": "2026-04-12T08:00:00Z", "opening_float": 50000}}"""
        ).asJsonObject
        val closedCash = JsonParser.parseString(
            """{"session": {"id": 8, "status": "closed"}}"""
        ).asJsonObject
        val openCash = JsonParser.parseString(
            """{"session": {"id": 10, "status": "open", "opened_at": "2026-04-12T09:00:00Z", "opening_float": 40000}}"""
        ).asJsonObject

        assertFalse(NestJsRiderJsonParsers.parseCashStatus(pendingCash, null).hasOpenSession)
        assertFalse(NestJsRiderJsonParsers.parseCashStatus(closedCash, null).hasOpenSession)
        val openSnap = NestJsRiderJsonParsers.parseCashStatus(openCash, null)
        assertTrue(openSnap.hasOpenSession)
        assertEquals("40000", openSnap.openingFloat)
    }

    @Test
    fun chasquiFormatters_formatsCopAndIsoDateInEsCo() {
        val formattedCop = ChasquiFormatters.formatCop(35000.0, "$")
        assertTrue("Expected COP format, got: $formattedCop", formattedCop.startsWith("$") && formattedCop.contains("35") && formattedCop.contains("000"))

        val formattedDate = ChasquiFormatters.formatDisplayDate("2026-04-12T18:45:00.000Z")
        assertFalse("ISO T/Z must not leak to UI", formattedDate.contains("T") || formattedDate.endsWith("Z"))
        assertTrue("Expected 2026 in formatted date: $formattedDate", formattedDate.contains("2026"))
    }
}
