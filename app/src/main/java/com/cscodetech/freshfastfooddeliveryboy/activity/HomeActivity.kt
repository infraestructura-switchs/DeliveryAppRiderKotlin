package com.cscodetech.freshfastfooddeliveryboy.activity

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.cscodetech.freshfastfooddeliveryboy.R
import com.cscodetech.freshfastfooddeliveryboy.feature.home.RiderHomeScreen
import com.cscodetech.freshfastfooddeliveryboy.feature.home.RiderHomeTab
import com.cscodetech.freshfastfooddeliveryboy.feature.home.RiderHomeViewModel
import com.cscodetech.freshfastfooddeliveryboy.model.PendingOrderItem
import com.cscodetech.freshfastfooddeliveryboy.ui.theme.ChasquiTheme
import com.cscodetech.freshfastfooddeliveryboy.utils.ApiMessageLocalizer
import com.cscodetech.freshfastfooddeliveryboy.utils.AppFeedback
import com.cscodetech.freshfastfooddeliveryboy.utils.AppSounds
import com.cscodetech.freshfastfooddeliveryboy.utils.RiderLiveTracking
import com.cscodetech.freshfastfooddeliveryboy.utils.SessionManager

/**
 * CHASQUI Domiciliarios HomeActivity migrated to Kotlin + Jetpack Compose + Material 3 + MVVM.
 * Preserves login gate, compliance gate, live tracking sync, order date/status filters,
 * pending/delivered/notifications/profile tabs, operational KPIs, and logout flow.
 */
class HomeActivity : LocaleAwareActivity(), OrderPendingDetailsActivity.PenddingFragment {

    private val viewModel: RiderHomeViewModel by viewModels()
    private lateinit var sessionManager: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        sessionManager = SessionManager(this)
        if (!sessionManager.isLoggedIn()) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }
        if (sessionManager.needsComplianceOnboarding()) {
            val compliance = Intent(this, RiderComplianceActivity::class.java)
            compliance.putExtra(RiderComplianceActivity.EXTRA_GATE_HOME, true)
            startActivity(compliance)
            finish()
            return
        }

        OrderPendingDetailsActivity.listener = this
        syncSessionToViewModel()

        val initialAvailable = sessionManager.getBooleanData("status")
        if (initialAvailable) {
            if (RiderLiveTracking.hasLocationPermission(this)) {
                RiderLiveTracking.syncAvailability(this, true)
            }
            viewModel.loadPendingOrders(reset = true)
        } else {
            viewModel.loadDeliveredOrders(reset = true)
        }

        setContent {
            ChasquiTheme {
                val state by viewModel.uiState.collectAsState()

                LaunchedEffect(state.sessionExpired) {
                    if (!state.sessionExpired) return@LaunchedEffect
                    RiderLiveTracking.stop(this@HomeActivity)
                    sessionManager.logoutUser()
                    AppFeedback.showLong(
                        this@HomeActivity,
                        "Tu sesión expiró o fue revocada. Inicia sesión nuevamente."
                    )
                    val intent = Intent(this@HomeActivity, LoginActivity::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    startActivity(intent)
                    finish()
                }

                LaunchedEffect(state.feedbackMessage) {
                    val msg = state.feedbackMessage ?: return@LaunchedEffect
                    AppFeedback.showLong(
                        this@HomeActivity,
                        ApiMessageLocalizer.localize(this@HomeActivity, msg)
                    )
                    viewModel.consumeFeedback()
                }

                LaunchedEffect(state.pendingOrders) {
                    if (state.isAvailable) {
                        RiderLiveTracking.syncFromOrders(this@HomeActivity, state.pendingOrders)
                    }
                }

                RiderHomeScreen(
                    state = state,
                    formatMoney = { raw -> sessionManager.formatMoney(raw) },
                    onSelectTab = { tab ->
                        if (tab == RiderHomeTab.PENDING && !sessionManager.getBooleanData("status")) {
                            AppFeedback.showLong(this@HomeActivity, R.string.rider_inactive_pending_blocked)
                        }
                        viewModel.selectTab(tab)
                    },
                    onRefresh = { viewModel.refreshCurrentTab() },
                    onPendingAllDates = viewModel::setPendingAllDates,
                    onPendingToday = viewModel::setPendingToday,
                    onPendingShiftDay = viewModel::shiftPendingDay,
                    onPendingPickDay = viewModel::setPendingDay,
                    onPendingStatusSelect = viewModel::setPendingStatus,
                    onLoadMorePending = { viewModel.loadPendingOrders(reset = false) },
                    onDeliveredAllDates = viewModel::setDeliveredAllDates,
                    onDeliveredToday = viewModel::setDeliveredToday,
                    onDeliveredShiftDay = viewModel::shiftDeliveredDay,
                    onDeliveredPickDay = viewModel::setDeliveredDay,
                    onLoadMoreDelivered = { viewModel.loadDeliveredOrders(reset = false) },
                    onOpenPendingOrder = { order ->
                        if (!sessionManager.getBooleanData("status")) {
                            AppFeedback.showLong(this@HomeActivity, R.string.rider_inactive_pending_blocked)
                        } else {
                            val intent = Intent(this@HomeActivity, OrderPendingDetailsActivity::class.java)
                            intent.putExtra("MyClass", order)
                            intent.putParcelableArrayListExtra("MyList", ArrayList(order.productinfo.orEmpty()))
                            startActivity(intent)
                        }
                    },
                    onTrackPendingOrder = { order ->
                        if (!sessionManager.getBooleanData("status")) {
                            AppFeedback.showLong(this@HomeActivity, R.string.rider_inactive_pending_blocked)
                        } else {
                            OrderTrackActivity.open(this@HomeActivity, order, ArrayList(order.productinfo.orEmpty()))
                        }
                    },
                    onOpenDeliveredOrder = { order ->
                        val intent = Intent(this@HomeActivity, OrderDeliverDetailsActivity::class.java)
                        intent.putExtra("MyClass", order)
                        intent.putParcelableArrayListExtra("MyList", ArrayList(order.productinfo.orEmpty()))
                        startActivity(intent)
                    },
                    onRequestAvailabilityToggle = { wantOnline ->
                        viewModel.toggleAvailability(wantOnline) { ok, rawMsg ->
                            if (!ok) {
                                val localized = ApiMessageLocalizer.localize(this@HomeActivity, rawMsg.orEmpty())
                                val fallback = if (wantOnline) {
                                    getString(R.string.compliance_block_generic)
                                } else {
                                    getString(R.string.error_unknown)
                                }
                                AppFeedback.showLong(this@HomeActivity, localized.ifBlank { fallback })
                                return@toggleAvailability
                            }
                            sessionManager.setBooleanData("status", wantOnline)
                            RiderLiveTracking.syncAvailability(this@HomeActivity, wantOnline)
                            if (wantOnline) {
                                if (!RiderLiveTracking.hasLocationPermission(this@HomeActivity)) {
                                    RiderLiveTracking.requestPermissions(this@HomeActivity, 41)
                                }
                                AppSounds.playAvailable(this@HomeActivity)
                                startActivity(Intent(this@HomeActivity, BaseAmountActivity::class.java))
                            } else {
                                AppSounds.playUnavailable(this@HomeActivity)
                            }
                        }
                    },
                    onOpenEditProfile = { startActivity(Intent(this@HomeActivity, ProfileActivity::class.java)) },
                    onOpenCashRegister = { startActivity(Intent(this@HomeActivity, CashRegisterActivity::class.java)) },
                    onOpenRecharge = { startActivity(Intent(this@HomeActivity, RechargeActivity::class.java)) },
                    onOpenCompliance = { startActivity(Intent(this@HomeActivity, RiderComplianceActivity::class.java)) },
                    onOpenWhatsApp = { startActivity(Intent(this@HomeActivity, WhatsAppActivity::class.java)) },
                    onOpenChangePassword = { startActivity(Intent(this@HomeActivity, ChangePasswordActivity::class.java)) },
                    onConfirmLogout = {
                        val token = sessionManager.getStringData(SessionManager.KEY_TOKEN)
                        val usesNest = com.cscodetech.freshfastfooddeliveryboy.core.network.ApiEnvironment.usesNestJs()
                        if (usesNest && !token.isNullOrBlank()) {
                            Thread {
                                com.cscodetech.freshfastfooddeliveryboy.core.network.AuthSessionCoordinator.executeLogout(
                                    usesNestJs = true,
                                    hasToken = true,
                                    remoteLogoutCall = {
                                        val resp = com.cscodetech.freshfastfooddeliveryboy.core.network.NestJsRiderMobileService
                                            .create(com.cscodetech.freshfastfooddeliveryboy.retrofit.APIClient.baseUrl) { token }
                                            .logout()
                                            .execute()
                                        resp.isSuccessful
                                    },
                                    clearLocalSession = { }
                                )
                            }.start()
                        } else {
                            viewModel.toggleAvailability(false) { _, _ -> }
                        }
                        RiderLiveTracking.stop(this@HomeActivity)
                        sessionManager.logoutUser()
                        com.cscodetech.freshfastfooddeliveryboy.core.network.AuthSessionCoordinator.resetOnNewSession()
                        startActivity(
                            Intent(this@HomeActivity, InfoActivity::class.java)
                                .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                        )
                        finish()
                    }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        OrderPendingDetailsActivity.listener = this
        syncSessionToViewModel()
        if (sessionManager.getBooleanData("status")) {
            RiderLiveTracking.syncAvailability(this, true)
        }
        viewModel.refreshCurrentTab()
    }

    override fun onDestroy() {
        if (OrderPendingDetailsActivity.listener == this) {
            OrderPendingDetailsActivity.listener = null
        }
        super.onDestroy()
    }

    override fun onClickItem(s: String, orderItem: PendingOrderItem) {
        viewModel.onOrderItemUpdated(s, orderItem)
    }

    private fun syncSessionToViewModel() {
        val user = sessionManager.getUserDetails("") ?: return
        val profile = sessionManager.complianceProfile
        viewModel.initSession(
            riderId = user.id.orEmpty(),
            riderName = user.name.orEmpty(),
            riderEmail = user.email.orEmpty(),
            riderMobile = user.mobile.orEmpty(),
            isAvailable = sessionManager.getBooleanData("status"),
            checkInNeighborhood = sessionManager.checkInNeighborhood.orEmpty(),
            cityId = user.cityId.orEmpty(),
            complianceCanActivate = sessionManager.canActivateCompliance(),
            complianceStatus = sessionManager.complianceStatus.orEmpty(),
            complianceReviewNote = profile?.reviewNote.orEmpty()
        )
    }
}
