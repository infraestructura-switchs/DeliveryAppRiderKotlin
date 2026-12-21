package com.cscodetech.freshfastfooddeliveryboy.activity

import android.graphics.BitmapFactory
import android.os.Bundle
import android.util.Base64
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.cscodetech.freshfastfooddeliveryboy.R
import com.cscodetech.freshfastfooddeliveryboy.feature.orders.RiderOrderDetailScreen
import com.cscodetech.freshfastfooddeliveryboy.feature.orders.RiderOrderDetailViewModel
import com.cscodetech.freshfastfooddeliveryboy.model.PendingOrderItem
import com.cscodetech.freshfastfooddeliveryboy.model.Productinfo
import com.cscodetech.freshfastfooddeliveryboy.ui.theme.ChasquiTheme
import com.cscodetech.freshfastfooddeliveryboy.utils.SessionManager

/**
 * CHASQUI Domiciliarios Delivered Order Details migrated to Kotlin + Jetpack Compose + MVVM.
 */
class OrderDeliverDetailsActivity : LocaleAwareActivity() {

    private val viewModel: RiderOrderDetailViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()
        val sessionManager = SessionManager(this)
        val user = sessionManager.getUserDetails("")
        @Suppress("DEPRECATION")
        val order = intent.getParcelableExtra<PendingOrderItem>("MyClass")
        if (order == null || user == null) {
            finish()
            return
        }
        @Suppress("DEPRECATION")
        val products = Productinfo.nonNull(intent.getParcelableArrayListExtra("MyList"))

        val signatureBitmap = order.sign?.takeIf { it.isNotBlank() }?.let { raw ->
            runCatching {
                val decoded = Base64.decode(raw, Base64.DEFAULT)
                BitmapFactory.decodeByteArray(decoded, 0, decoded.size)
            }.getOrNull()
        }

        val received = order.collectedAmount?.trim().orEmpty()
        val change = order.changeAmount?.trim().orEmpty()
        val changeVal = change.replace(',', '.').toDoubleOrNull() ?: 0.0
        val settlement = buildString {
            if (received.isNotEmpty()) {
                append("${getString(R.string.label_received_amount)}: ${sessionManager.formatMoney(received)}")
            }
            if (changeVal > 0) {
                if (isNotEmpty()) append(" · ")
                append("${getString(R.string.label_change_given)}: ${sessionManager.formatMoney(change)}")
            }
        }.ifBlank { null }

        viewModel.init(order.status.orEmpty().ifBlank { "completed" }, emptyList())
        viewModel.loadTimeline(user.id.orEmpty(), order.orderid.orEmpty())

        setContent {
            ChasquiTheme {
                val state by viewModel.uiState.collectAsState()
                RiderOrderDetailScreen(
                    title = getString(R.string.order_delivered_details_title),
                    isDeliveredMode = true,
                    order = order,
                    products = products,
                    state = state,
                    formatMoney = { raw -> sessionManager.formatMoney(raw) },
                    formatMoneyDouble = { v -> sessionManager.formatMoney(v) },
                    signatureBitmap = signatureBitmap,
                    settlementSummary = settlement,
                    onBack = { finish() }
                )
            }
        }
    }
}
