package com.cscodetech.freshfastfooddeliveryboy.feature.integration

import com.cscodetech.freshfastfooddeliveryboy.feature.cash.CashSessionSnapshot
import com.cscodetech.freshfastfooddeliveryboy.model.PendingOrderItem
import com.cscodetech.freshfastfooddeliveryboy.model.User
import com.cscodetech.freshfastfooddeliveryboy.utils.CashJson
import com.google.gson.JsonArray
import com.google.gson.JsonObject

/**
 * Pure mappers from NestJS /api/mobile/v1/rider/... JSON payloads to Android domain models.
 * Keeps existing ViewModels and Compose screens decoupled from wire format differences.
 */
object NestJsRiderMappers {

    fun mapProfileToUser(profile: JsonObject, loginUserId: String? = null): User = User().apply {
        id = CashJson.asString(profile, "id").ifBlank { loginUserId.orEmpty() }
        name = CashJson.asString(profile, "name")
        mobile = CashJson.asString(profile, "mobile")
        email = CashJson.asString(profile, "email")
        status = CashJson.asString(profile, "status")
        password = "" // Security M03: never store plaintext password
    }

    fun mapOrdersPage(raw: JsonObject): List<PendingOrderItem> {
        val arr: JsonArray = raw.get("items")?.takeIf { it.isJsonArray }?.asJsonArray ?: return emptyList()
        return buildList {
            for (i in 0 until arr.size()) {
                val obj = arr.get(i)?.takeIf { it.isJsonObject }?.asJsonObject ?: continue
                add(
                    PendingOrderItem().apply {
                        orderid = CashJson.asString(obj, "id")
                        odate = CashJson.asString(obj, "order_date")
                        status = CashJson.asString(obj, "status")
                        total = CashJson.asString(obj, "total")
                        paymentStatus = CashJson.asString(obj, "payment_status")
                    }
                )
            }
        }
    }

    fun mapCashAndEarnings(cashRaw: JsonObject?, earningsRaw: JsonObject?): CashSessionSnapshot {
        val session = cashRaw?.get("session")?.takeIf { it.isJsonObject }?.asJsonObject
        val shift = earningsRaw?.get("shift")?.takeIf { it.isJsonObject }?.asJsonObject
        val open = session != null || "open".equals(CashJson.asString(shift, "session_status"), ignoreCase = true)
        return CashSessionSnapshot(
            hasOpenSession = open,
            openedAt = CashJson.asString(session, "opened_at"),
            openingFloat = CashJson.firstNonEmpty(CashJson.asString(shift, "opening_float"), "0"),
            receivedCash = CashJson.firstNonEmpty(CashJson.asString(shift, "received_cash"), CashJson.asString(shift, "received_total"), "0"),
            earned = CashJson.firstNonEmpty(CashJson.asString(earningsRaw, "earned_total"), "0"),
            ordersCount = CashJson.firstNonEmpty(CashJson.asString(earningsRaw, "orders_count"), "0"),
            deliveredCash = CashJson.firstNonEmpty(CashJson.asString(shift, "cash_delivered"), "0"),
            heldCash = CashJson.firstNonEmpty(CashJson.asString(shift, "cash_held"), "0"),
            expectedCash = CashJson.firstNonEmpty(CashJson.asString(shift, "expected_cash"), "0")
        )
    }
}
