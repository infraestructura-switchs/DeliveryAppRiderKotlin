package com.cscodetech.freshfastfooddeliveryboy.activity

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Geocoder
import android.net.Uri
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.app.ActivityCompat
import com.cscodetech.freshfastfooddeliveryboy.R
import com.cscodetech.freshfastfooddeliveryboy.feature.orders.RiderOrderDetailEffect
import com.cscodetech.freshfastfooddeliveryboy.feature.orders.RiderOrderDetailScreen
import com.cscodetech.freshfastfooddeliveryboy.feature.orders.RiderOrderDetailViewModel
import com.cscodetech.freshfastfooddeliveryboy.model.PendingOrderItem
import com.cscodetech.freshfastfooddeliveryboy.model.Productinfo
import com.cscodetech.freshfastfooddeliveryboy.ui.theme.ChasquiTheme
import com.cscodetech.freshfastfooddeliveryboy.utils.ApiMessageLocalizer
import com.cscodetech.freshfastfooddeliveryboy.utils.AppFeedback
import com.cscodetech.freshfastfooddeliveryboy.utils.AppSounds
import com.cscodetech.freshfastfooddeliveryboy.utils.OrderCoords
import com.cscodetech.freshfastfooddeliveryboy.utils.RiderLiveTracking
import com.cscodetech.freshfastfooddeliveryboy.utils.SessionManager
import java.util.Locale

/**
 * CHASQUI Domiciliarios Pending Order Details migrated to Kotlin + Jetpack Compose + MVVM.
 * Eliminates legacy RFAB library usage while preserving all accept/reject/deliver/issue/track/call flows.
 */
class OrderPendingDetailsActivity : LocaleAwareActivity() {

    interface PenddingFragment {
        fun onClickItem(s: String, orderItem: PendingOrderItem)
    }

    companion object {
        @JvmField
        var listener: PenddingFragment? = null
    }

    private val viewModel: RiderOrderDetailViewModel by viewModels()
    private lateinit var sessionManager: SessionManager
    private lateinit var order: PendingOrderItem
    private lateinit var products: ArrayList<Productinfo>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()
        sessionManager = SessionManager(this)
        val user = sessionManager.getUserDetails("")
        @Suppress("DEPRECATION")
        val incomingOrder = intent.getParcelableExtra<PendingOrderItem>("MyClass")
        if (incomingOrder == null || user == null) {
            finish()
            return
        }
        order = incomingOrder
        @Suppress("DEPRECATION")
        products = Productinfo.nonNull(intent.getParcelableArrayListExtra("MyList"))
        order.productinfo = products

        val defaultIssues = listOf(
            getString(R.string.order_issue_ongoing),
            getString(R.string.order_issue_payment),
            getString(R.string.order_issue_address),
            getString(R.string.order_issue_other)
        )
        viewModel.init(order.status.orEmpty(), defaultIssues)
        viewModel.loadTimeline(user.id.orEmpty(), order.orderid.orEmpty())
        viewModel.loadIssues(user.id.orEmpty(), Locale.getDefault().language)

        if (OrderCoords.isLiveStatus(order.statusRaw)) {
            RiderLiveTracking.start(this)
        }

        setContent {
            ChasquiTheme {
                val state by viewModel.uiState.collectAsState()

                LaunchedEffect(state.effect) {
                    when (val eff = state.effect) {
                        is RiderOrderDetailEffect.Accepted -> {
                            AppFeedback.show(
                                this@OrderPendingDetailsActivity,
                                ApiMessageLocalizer.localize(this@OrderPendingDetailsActivity, eff.message)
                            )
                            AppSounds.playAccept(this@OrderPendingDetailsActivity)
                            order.status = "processing"
                            listener?.onClickItem("processing", order)
                            RiderLiveTracking.start(this@OrderPendingDetailsActivity)
                            viewModel.consumeEffect()
                        }
                        is RiderOrderDetailEffect.Closed -> {
                            AppFeedback.show(
                                this@OrderPendingDetailsActivity,
                                ApiMessageLocalizer.localize(this@OrderPendingDetailsActivity, eff.message)
                            )
                            AppSounds.playClose(this@OrderPendingDetailsActivity)
                            listener?.onClickItem("reject", order)
                            viewModel.consumeEffect()
                            finish()
                        }
                        null -> Unit
                    }
                }

                RiderOrderDetailScreen(
                    title = getString(R.string.order_pending_details_title),
                    isDeliveredMode = false,
                    order = order,
                    products = products,
                    state = state,
                    formatMoney = { raw -> sessionManager.formatMoney(raw) },
                    formatMoneyDouble = { v -> sessionManager.formatMoney(v) },
                    onBack = { finish() },
                    onCallCustomer = { callCustomer() },
                    onOpenMap = { openExternalMap() },
                    onTrackOrder = { OrderTrackActivity.open(this@OrderPendingDetailsActivity, order, products) },
                    onAccept = {
                        if (!sessionManager.getBooleanData("status")) {
                            AppFeedback.showLong(this@OrderPendingDetailsActivity, R.string.rider_inactive_pending_blocked)
                        } else {
                            viewModel.acceptOrder(user.id.orEmpty(), order.orderid.orEmpty())
                        }
                    },
                    onReject = {
                        if (!sessionManager.getBooleanData("status")) {
                            AppFeedback.showLong(this@OrderPendingDetailsActivity, R.string.rider_inactive_pending_blocked)
                        } else {
                            viewModel.rejectOrder(user.id.orEmpty(), order.orderid.orEmpty())
                        }
                    },
                    onDeliver = {
                        if (!sessionManager.getBooleanData("status")) {
                            AppFeedback.showLong(this@OrderPendingDetailsActivity, R.string.rider_inactive_pending_blocked)
                        } else if (order.shouldCollectPayment()) {
                            startActivity(
                                Intent(this@OrderPendingDetailsActivity, CollectPaymentActivity::class.java)
                                    .putExtra("oid", order.orderid)
                                    .putExtra("rid", user.id)
                                    .putExtra("total", order.total)
                            )
                        } else {
                            startActivity(
                                Intent(this@OrderPendingDetailsActivity, SignatureActivity::class.java)
                                    .putExtra("oid", order.orderid)
                                    .putExtra("rid", user.id)
                                    .putExtra("collect_payment", false)
                            )
                        }
                    },
                    onReportIssue = { comment ->
                        viewModel.reportIssueAndCancel(user.id.orEmpty(), order.orderid.orEmpty(), comment)
                    }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (::order.isInitialized && OrderCoords.isLiveStatus(order.statusRaw)) {
            RiderLiveTracking.start(this)
        }
    }

    private fun callCustomer() {
        val mobile = order.mobile.orEmpty().trim()
        if (mobile.isEmpty()) return
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.CALL_PHONE) != PackageManager.PERMISSION_GRANTED) {
            startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$mobile")))
            return
        }
        startActivity(Intent(Intent.ACTION_CALL, Uri.parse("tel:$mobile")))
    }

    private fun openExternalMap() {
        val address = order.delivery.orEmpty().trim()
        if (address.isEmpty()) return
        runCatching {
            @Suppress("DEPRECATION")
            val results = Geocoder(this).getFromLocationName(address, 1)
            val loc = results?.firstOrNull()
            val uri = if (loc != null) {
                String.format(Locale.ENGLISH, "geo:%f,%f?q=%s", loc.latitude, loc.longitude, Uri.encode(address))
            } else {
                "geo:0,0?q=${Uri.encode(address)}"
            }
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(uri)))
        }
    }
}
