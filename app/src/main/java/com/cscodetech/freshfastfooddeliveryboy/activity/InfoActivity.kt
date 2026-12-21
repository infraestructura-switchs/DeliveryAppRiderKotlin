package com.cscodetech.freshfastfooddeliveryboy.activity

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.cscodetech.freshfastfooddeliveryboy.R
import com.cscodetech.freshfastfooddeliveryboy.ui.components.ChasquiAppBadge
import com.cscodetech.freshfastfooddeliveryboy.ui.components.ChasquiCard
import com.cscodetech.freshfastfooddeliveryboy.ui.components.ChasquiPrimaryButton
import com.cscodetech.freshfastfooddeliveryboy.ui.components.ChasquiSystemBars
import com.cscodetech.freshfastfooddeliveryboy.ui.theme.ChasquiColors
import com.cscodetech.freshfastfooddeliveryboy.ui.theme.ChasquiTheme
import com.cscodetech.freshfastfooddeliveryboy.utils.SessionManager

/**
 * Welcome / boot router migrated to CHASQUI V1 Compose.
 * Eliminates pixelated logo and English "Login Now", while keeping exact session routing.
 */
class InfoActivity : LocaleAwareActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()

        val sessionManager = SessionManager(this)
        if (sessionManager.isLoggedIn) {
            if (sessionManager.needsComplianceOnboarding()) {
                val compliance = Intent(this, RiderComplianceActivity::class.java)
                compliance.putExtra(RiderComplianceActivity.EXTRA_GATE_HOME, true)
                startActivity(compliance)
            } else {
                startActivity(Intent(this, HomeActivity::class.java))
            }
            finish()
            return
        }

        setContent {
            ChasquiTheme {
                ChasquiSystemBars(statusBarColor = ChasquiColors.Background, darkIcons = true)
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ChasquiColors.Background)
                        .systemBarsPadding()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 22.dp, vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.chasqui_logo_official),
                        contentDescription = stringResource(id = R.string.chasqui_badge_rider),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .width(196.dp)
                            .height(68.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    ChasquiAppBadge(label = stringResource(id = R.string.chasqui_badge_rider))
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = stringResource(id = R.string.chasqui_tagline),
                        style = MaterialTheme.typography.bodyMedium,
                        color = ChasquiColors.BrandPrimary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    ChasquiCard {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = stringResource(id = R.string.chasqui_welcome_rider_title),
                                style = MaterialTheme.typography.titleLarge,
                                color = ChasquiColors.TextPrimary,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = stringResource(id = R.string.chasqui_welcome_rider_desc),
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            ChasquiPrimaryButton(
                                text = stringResource(id = R.string.chasqui_action_sign_in),
                                onClick = {
                                    startActivity(Intent(this@InfoActivity, LoginActivity::class.java))
                                    finish()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
