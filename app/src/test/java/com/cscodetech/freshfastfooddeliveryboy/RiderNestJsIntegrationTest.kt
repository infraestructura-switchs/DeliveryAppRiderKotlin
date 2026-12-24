package com.cscodetech.freshfastfooddeliveryboy

import com.cscodetech.freshfastfooddeliveryboy.core.network.ApiEnvironment
import com.cscodetech.freshfastfooddeliveryboy.core.network.NestJsRiderMobileService
import com.cscodetech.freshfastfooddeliveryboy.feature.integration.NestJsRiderMappers
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assume
import org.junit.Test
import java.io.File
import java.net.Socket

class RiderNestJsIntegrationTest {

    @Test
    fun mappers_mapNestJsProfileOrdersAndCashCleanly() {
        val profile = JsonParser.parseString(
            """{"id":8001,"name":"Mateo Nest","mobile":"3000000002","email":"rider@lab.test","status":1}"""
        ).asJsonObject
        val user = NestJsRiderMappers.mapProfileToUser(profile)
        assertEquals("8001", user.id)
        assertEquals("Mateo Nest", user.name)
        assertEquals("", user.password)

        val ordersRaw = JsonParser.parseString(
            """{"items":[{"id":99,"oid":"CHQ-99","order_date":"2026-12-18","status":"assigned","total":"25000","payment_status":"pending"}],"limit":20,"offset":0,"has_more":false}"""
        ).asJsonObject
        val orders = NestJsRiderMappers.mapOrdersPage(ordersRaw)
        assertEquals(1, orders.size)
        assertEquals("99", orders.first().orderid)
        assertEquals("25000", orders.first().total)

        val earningsRaw = JsonParser.parseString(
            """{"earned_total":"14000","orders_count":2,"shift":{"session_status":"open","opening_float":"50000","received_cash":"30000","expected_cash":"80000","cash_delivered":"10000","cash_held":"20000"}}"""
        ).asJsonObject
        val snap = NestJsRiderMappers.mapCashAndEarnings(null, earningsRaw)
        assertTrue(snap.hasOpenSession)
        assertEquals("14000", snap.earned)
        assertEquals("80000", snap.expectedCash)
    }

    @Test
    fun environment_resolvesPort6284AsIntegratedLab() {
        assertEquals(ApiEnvironment.INTEGRATED_LAB, ApiEnvironment.resolve("http://127.0.0.1:6284/", true))
        assertEquals(ApiEnvironment.INTEGRATED_LAB, ApiEnvironment.resolve("http://10.0.2.2:6284/", true))
        assertEquals(ApiEnvironment.MOCK_LAB, ApiEnvironment.resolve("http://127.0.0.1:18080/", true))
    }

    @Test
    fun liveIntegratedLab_riderAuthSessionProfileOrdersCashAndLogout() {
        Assume.assumeTrue(
            "Skipping live 6284 test unless -DrunNestJsTests=true",
            "true".equals(System.getProperty("runNestJsTests"), ignoreCase = true)
        )
        val portOpen = runCatching { Socket("127.0.0.1", 6284).use { true } }.getOrDefault(false)
        Assume.assumeTrue("Skipping live 6284 test when chasqui-mobile-lab is offline", portOpen)

        val acctFile = listOf(
            File("../../LOCAL-INFRA/.local/mobile-lab/accounts.json"),
            File("../../../LOCAL-INFRA/.local/mobile-lab/accounts.json")
        ).firstOrNull { it.exists() }
        Assume.assumeNotNull("Local synthetic accounts.json required for live 6284 test", acctFile)

        val rider = JsonParser.parseString(acctFile!!.readText()).asJsonObject.getAsJsonObject("rider")
        var activeToken: String? = null
        val api = NestJsRiderMobileService.create("http://127.0.0.1:6284/") { activeToken }

        val loginResp = api.login(JsonObject().apply {
            addProperty("mobile", rider.get("mobile").asString)
            addProperty("password", rider.get("password").asString)
        }).execute()
        assertEquals(200, loginResp.code())
        val loginBody = loginResp.body()!!
        activeToken = loginBody.get("token").asString
        assertFalse(activeToken.isNullOrBlank())
        assertEquals("rider", loginBody.get("kind").asString)

        val sessionResp = api.session().execute()
        assertEquals(200, sessionResp.code())

        val profileResp = api.profile().execute()
        assertEquals(200, profileResp.code())
        val mappedUser = NestJsRiderMappers.mapProfileToUser(profileResp.body()!!)
        assertTrue(mappedUser.id.isNotBlank())
        assertEquals("", mappedUser.password)

        val ordersResp = api.orders().execute()
        assertEquals(200, ordersResp.code())
        val orders = NestJsRiderMappers.mapOrdersPage(ordersResp.body()!!)
        assertNotNull(orders)
        if (orders.isNotEmpty()) {
            val firstId = orders.first().orderid
            val detailResp = api.orderDetail(firstId).execute()
            assertEquals(200, detailResp.code())
            val timelineResp = api.orderTimeline(firstId).execute()
            assertEquals(200, timelineResp.code())
        }

        val issuesResp = api.orderIssues().execute()
        assertEquals(200, issuesResp.code())

        val notiResp = api.notifications().execute()
        assertEquals(200, notiResp.code())

        val cashResp = api.cashStatus().execute()
        assertEquals(200, cashResp.code())

        val earningsResp = api.earnings().execute()
        assertEquals(200, earningsResp.code())

        val reportResp = api.cashReport("2026-12-01", "2026-12-19").execute()
        assertEquals(200, reportResp.code())

        val ledgerResp = api.ledger().execute()
        assertEquals(200, ledgerResp.code())

        // Security & contract consistency checks against live NestJS 6284
        // 1. Cross-role isolation: rider Bearer token must be rejected on client profile
        val rawHttp = okhttp3.OkHttpClient()
        val crossRoleReq = okhttp3.Request.Builder()
            .url("http://127.0.0.1:6284/api/mobile/v1/client/profile")
            .header("Authorization", "Bearer $activeToken")
            .build()
        rawHttp.newCall(crossRoleReq).execute().use { resp ->
            assertTrue("Expected 401/403 for rider token on client endpoint, got ${resp.code}", resp.code in listOf(401, 403))
        }

        // 2. Unauthorized / non-existent order transitions must fail cleanly (400/403/404)
        val invalidRespond = api.respondOrder("999999999", JsonObject().apply {
            addProperty("action", "accept")
        }).execute()
        assertTrue("Expected 400/403/404 on non-assigned order respond, got ${invalidRespond.code()}", invalidRespond.code() in listOf(400, 403, 404))

        val invalidCancel = api.cancelOrder("999999999", JsonObject().apply {
            addProperty("comment", "")
        }).execute()
        assertTrue("Expected 400/403/404 on empty-comment cancel, got ${invalidCancel.code()}", invalidCancel.code() in listOf(400, 403, 404))

        val invalidComplete = api.completeOrder("999999999", JsonObject().apply {
            addProperty("signature", "data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mNk+A8AAQUBAScY42YAAAAASUVORK5CYII=")
        }).execute()
        assertTrue("Expected 400/403/404 on non-assigned order complete, got ${invalidComplete.code()}", invalidComplete.code() in listOf(400, 403, 404))

        // 3. Recharge validation rejects non-positive amount (400) without mutating DB
        val invalidRecharge = api.createRecharge(JsonObject().apply {
            addProperty("amount", 0)
            addProperty("idempotency_key", "rch-invalid-check-0001")
        }).execute()
        assertEquals(400, invalidRecharge.code())

        // 4. Cash open contract (200/201 if closed, 400/409 if already open)
        val cashOpenResp = api.cashOpen(JsonObject().apply {
            addProperty("opening_float", 0)
        }).execute()
        assertTrue("Expected 200/201/400/409 on cashOpen, got ${cashOpenResp.code()}", cashOpenResp.code() in listOf(200, 201, 400, 409))

        val logoutResp = api.logout().execute()
        assertEquals(200, logoutResp.code())
        assertTrue(logoutResp.body()!!.get("revoked").asBoolean)

        // Verify token is actually revoked in MariaDB after logout
        val afterLogout = api.session().execute()
        assertEquals(401, afterLogout.code())
    }
}
