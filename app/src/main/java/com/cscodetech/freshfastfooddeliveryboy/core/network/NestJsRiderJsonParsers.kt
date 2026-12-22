package com.cscodetech.freshfastfooddeliveryboy.core.network

import com.cscodetech.freshfastfooddeliveryboy.feature.cash.CashEarnOrderItem
import com.cscodetech.freshfastfooddeliveryboy.feature.cash.CashOrdersSnapshot
import com.cscodetech.freshfastfooddeliveryboy.feature.cash.CashReportSnapshot
import com.cscodetech.freshfastfooddeliveryboy.feature.cash.CashSessionSnapshot
import com.cscodetech.freshfastfooddeliveryboy.feature.cash.RechargePage
import com.cscodetech.freshfastfooddeliveryboy.feature.cash.RechargeRecord
import com.cscodetech.freshfastfooddeliveryboy.utils.CashJson
import com.google.gson.JsonElement
import com.google.gson.JsonObject

/**
 * Pure JSON parsers for M02-A06 (CON-03): resolves all 6 structural incompatibilities
 * between NestJS /api/mobile/v1/rider/... responses and legacy PHP wrappers.
 * Never treats missing/malformed payloads as financial confirmation or open sessions.
 */
object NestJsRiderJsonParsers {

    /**
     * CON-03 #1: GET /api/mobile/v1/rider/earnings
     * NestJS returns orders & orders_count at root; PHP wraps them inside "shift".
     */
    fun parseCashOrders(raw: JsonObject): CashOrdersSnapshot {
        val shift = raw.get("shift")?.takeIf { it.isJsonObject }?.asJsonObject
        val ordersArr = raw.get("orders")?.takeIf { it.isJsonArray }?.asJsonArray
            ?: shift?.get("orders")?.takeIf { it.isJsonArray }?.asJsonArray

        val hasRootShape = raw.has("orders") || raw.has("orders_count") || raw.has("earned_total")
        if (shift == null && !hasRootShape) {
            return CashOrdersSnapshot(hasShift = false)
        }

        val orders = buildList {
            if (ordersArr != null) {
                for (i in 0 until ordersArr.size()) {
                    val row = ordersArr.get(i)?.takeIf { it.isJsonObject }?.asJsonObject ?: continue
                    add(
                        CashEarnOrderItem(
                            orderId = CashJson.asString(row, "order_id"),
                            riderAmount = CashJson.asString(row, "rider_amount"),
                            deliveryFee = CashJson.asString(row, "delivery_fee"),
                            completedAt = CashJson.asString(row, "completed_at")
                        )
                    )
                }
            }
        }

        val ordersCount = CashJson.firstNonEmpty(
            CashJson.asString(raw, "orders_count"),
            CashJson.asString(shift, "orders_count"),
            orders.size.toString()
        )
        val riderPct = CashJson.firstNonEmpty(
            CashJson.asString(raw, "rider_pct"),
            CashJson.asString(shift, "rider_pct"),
            "0"
        )
        val rechargeBalance = CashJson.firstNonEmpty(
            CashJson.asString(raw, "recharge_balance"),
            CashJson.asString(shift, "recharge_balance"),
            "0"
        )
        val hasShift = shift != null || orders.isNotEmpty() || ordersCount != "0"

        return CashOrdersSnapshot(
            ordersCount = ordersCount,
            riderPct = riderPct,
            rechargeBalance = rechargeBalance,
            orders = orders,
            hasShift = hasShift
        )
    }

    /**
     * CON-03 #2: GET /api/mobile/v1/rider/cash/report
     * NestJS returns a flat root object; PHP wraps keys inside "report" and/or "dashboard".
     */
    fun parseCashReport(
        raw: JsonObject,
        fallbackFrom: String,
        fallbackTo: String
    ): CashReportSnapshot {
        val report = raw.get("report")?.takeIf { it.isJsonObject }?.asJsonObject ?: raw
        val dashboard = raw.get("dashboard")?.takeIf { it.isJsonObject }?.asJsonObject ?: report

        val fromRes = CashJson.firstNonEmpty(CashJson.asString(report, "from"), fallbackFrom)
        val toRes = CashJson.firstNonEmpty(CashJson.asString(report, "to"), fallbackTo)
        val sessionsCount = CashJson.firstNonEmpty(
            CashJson.asString(dashboard, "sessions_count"),
            if (report.has("sessions") && report.get("sessions").isJsonArray)
                report.getAsJsonArray("sessions").size().toString() else "0"
        )
        val chart = when {
            report.has("chart") && report.get("chart").isJsonObject -> report.getAsJsonObject("chart")
            dashboard.has("chart") && dashboard.get("chart").isJsonObject -> dashboard.getAsJsonObject("chart")
            else -> null
        }
        val movements = report.get("movements")?.takeIf { it.isJsonArray }?.asJsonArray
        val openingFloat = CashJson.firstNonEmpty(
            CashJson.asString(dashboard, "opening_float"),
            CashJson.asString(dashboard, "opening_float_total"),
            "0"
        )
        val onHand = CashJson.firstNonEmpty(
            CashJson.asString(chart, "balance_on_hand"),
            CashJson.asString(dashboard, "balance_on_hand"),
            CashJson.sumStrings(CashJson.asString(dashboard, "cash_held"), openingFloat)
        ).ifBlank { "0" }
        var totalIn = CashJson.firstNonEmpty(
            CashJson.asString(chart, "total_in"),
            CashJson.asString(dashboard, "total_in")
        )
        var totalOut = CashJson.firstNonEmpty(
            CashJson.asString(chart, "total_out"),
            CashJson.asString(dashboard, "total_out")
        )
        var points = CashJson.parseChartPoints(chart)
        if (points.isEmpty() && movements != null) {
            val fakeShift = JsonObject().apply { addProperty("opening_float", openingFloat) }
            val fallback = CashJson.buildChartFromMovements(fakeShift, movements)
            points = fallback.points
            if (totalIn.isBlank()) totalIn = fallback.totalIn
            if (totalOut.isBlank()) totalOut = fallback.totalOut
        }
        if (totalIn.isBlank()) {
            totalIn = CashJson.firstNonEmpty(
                CashJson.asString(dashboard, "received_total"),
                CashJson.asString(dashboard, "cash_collected"),
                "0"
            )
        }
        if (totalOut.isBlank()) {
            totalOut = CashJson.firstNonEmpty(CashJson.asString(dashboard, "cash_delivered"), "0")
        }

        return CashReportSnapshot(
            from = fromRes,
            to = toRes,
            sessionsCount = sessionsCount,
            ordersCount = CashJson.firstNonEmpty(CashJson.asString(dashboard, "orders_count"), "0"),
            openingFloat = openingFloat,
            receivedTotal = CashJson.firstNonEmpty(
                CashJson.asString(dashboard, "received_total"),
                CashJson.asString(dashboard, "cash_collected"),
                "0"
            ),
            earnedTotal = CashJson.asString(dashboard, "earned_total").ifBlank { "0" },
            expectedCash = CashJson.firstNonEmpty(
                CashJson.asString(dashboard, "expected_cash"),
                CashJson.asString(dashboard, "expected_cash_total"),
                "0"
            ),
            cashDelivered = CashJson.asString(dashboard, "cash_delivered").ifBlank { "0" },
            cashHeld = CashJson.asString(dashboard, "cash_held").ifBlank { "0" },
            onHand = onHand,
            totalIn = totalIn,
            totalOut = totalOut,
            chartPoints = points
        )
    }

    /**
     * CON-03 #3: GET /api/mobile/v1/rider/order-issues
     * NestJS returns localized fields "title_es" / "title_en" instead of only "title"/"label"/"name".
     */
    fun parseOrderIssues(raw: JsonElement?, lang: String = "es"): List<String> {
        if (raw == null || raw.isJsonNull) return emptyList()
        val arr = when {
            raw.isJsonArray -> raw.asJsonArray
            raw.isJsonObject -> raw.asJsonObject.get("items")?.takeIf { it.isJsonArray }?.asJsonArray
                ?: raw.asJsonObject.get("order_issues")?.takeIf { it.isJsonArray }?.asJsonArray
                ?: raw.asJsonObject.get("data")?.takeIf { it.isJsonArray }?.asJsonArray
            else -> null
        } ?: return emptyList()

        val preferEn = lang.startsWith("en", ignoreCase = true)
        return buildList {
            for (i in 0 until arr.size()) {
                val obj = arr.get(i)?.takeIf { it.isJsonObject }?.asJsonObject ?: continue
                val title = if (preferEn) {
                    CashJson.firstNonEmpty(
                        CashJson.asString(obj, "title_en"),
                        CashJson.asString(obj, "title_es"),
                        CashJson.asString(obj, "title"),
                        CashJson.asString(obj, "label"),
                        CashJson.asString(obj, "name")
                    )
                } else {
                    CashJson.firstNonEmpty(
                        CashJson.asString(obj, "title_es"),
                        CashJson.asString(obj, "title_en"),
                        CashJson.asString(obj, "title"),
                        CashJson.asString(obj, "label"),
                        CashJson.asString(obj, "name")
                    )
                }
                if (title.isNotBlank()) add(title.trim())
            }
        }
    }

    /**
     * CON-03 #4: POST /api/mobile/v1/rider/cash/transactions/:id/handover
     * NestJS returns an acknowledgement {id, status} rather than the full movements array.
     * Caller must refresh cashStatus() when this returns true.
     */
    fun isValidHandoverAck(raw: JsonObject?): Boolean {
        if (raw == null) return false
        val id = CashJson.asString(raw, "id")
        val status = CashJson.asString(raw, "status")
        return id.isNotBlank() && status.isNotBlank()
    }

    /**
     * CON-03 #5: GET /api/mobile/v1/rider/ledger
     * NestJS returns "recharges_has_more" instead of PHP's "has_more".
     */
    fun parseRecharges(raw: JsonObject, offset: Int, limit: Int): RechargePage {
        val balance = CashJson.firstNonEmpty(
            CashJson.asString(raw, "balance"),
            CashJson.asString(raw, "max_total"),
            "0"
        )
        val hasMoreStr = CashJson.firstNonEmpty(
            CashJson.asString(raw, "recharges_has_more"),
            CashJson.asString(raw, "has_more")
        )
        val hasMore = hasMoreStr == "1" || hasMoreStr.equals("true", ignoreCase = true)
        val nextOffset = CashJson.asString(raw, "next_offset").toIntOrNull() ?: (offset + limit)
        val arr = raw.get("recharges")?.takeIf { it.isJsonArray }?.asJsonArray
        val list = buildList {
            if (arr != null) {
                for (i in 0 until arr.size()) {
                    val row = arr.get(i)?.takeIf { it.isJsonObject }?.asJsonObject ?: continue
                    add(
                        RechargeRecord(
                            amount = CashJson.asString(row, "amount"),
                            status = CashJson.asString(row, "status"),
                            reloadDate = CashJson.asString(row, "reload_date")
                        )
                    )
                }
            }
        }
        return RechargePage(
            balance = balance,
            recharges = list,
            hasMore = hasMore,
            nextOffset = nextOffset
        )
    }

    /**
     * CON-03 #6: GET /api/mobile/v1/rider/cash
     * Strictly requires session.status == "open" (never classifies "pending_approval" or "closed" as open).
     */
    fun parseCashStatus(cashRaw: JsonObject?, earningsRaw: JsonObject?): CashSessionSnapshot {
        val session = cashRaw?.get("session")?.takeIf { it.isJsonObject }?.asJsonObject
        val shift = earningsRaw?.get("shift")?.takeIf { it.isJsonObject }?.asJsonObject
        val sessionStatus = CashJson.asString(session, "status")
        val open = if (session != null) {
            sessionStatus.equals("open", ignoreCase = true)
        } else {
            "open".equals(CashJson.asString(shift, "session_status"), ignoreCase = true)
        }
        return CashSessionSnapshot(
            hasOpenSession = open,
            openedAt = CashJson.asString(session, "opened_at"),
            openingFloat = CashJson.firstNonEmpty(
                CashJson.asString(session, "opening_float"),
                CashJson.asString(shift, "opening_float"),
                "0"
            ),
            receivedCash = CashJson.firstNonEmpty(
                CashJson.asString(shift, "received_cash"),
                CashJson.asString(shift, "received_total"),
                CashJson.asString(cashRaw, "received_total"),
                "0"
            ),
            earned = CashJson.firstNonEmpty(
                CashJson.asString(earningsRaw, "earned_total"),
                CashJson.asString(shift, "earned_total"),
                "0"
            ),
            ordersCount = CashJson.firstNonEmpty(
                CashJson.asString(earningsRaw, "orders_count"),
                CashJson.asString(shift, "orders_count"),
                "0"
            ),
            deliveredCash = CashJson.firstNonEmpty(
                CashJson.asString(shift, "cash_delivered"),
                CashJson.asString(cashRaw, "cash_delivered"),
                "0"
            ),
            heldCash = CashJson.firstNonEmpty(
                CashJson.asString(shift, "cash_held"),
                CashJson.asString(cashRaw, "cash_held"),
                "0"
            ),
            expectedCash = CashJson.firstNonEmpty(
                CashJson.asString(shift, "expected_cash"),
                CashJson.asString(session, "expected_cash"),
                "0"
            )
        )
    }
}
