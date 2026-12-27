package com.northfield.glossmark

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import app.cash.turbine.test
import com.northfield.glossmark.data.ai.FirebaseWalkaroundAiAnalyzer
import com.northfield.glossmark.data.billing.BillingProducts
import com.northfield.glossmark.data.billing.PlayBillingRepository
import com.northfield.glossmark.data.billing.ProPlanTier
import com.northfield.glossmark.data.local.PreferencesRepository
import com.northfield.glossmark.domain.PanelReading
import com.northfield.glossmark.domain.VehicleInspection
import com.northfield.glossmark.domain.VehicleZone
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class BillingAndAiFallbackTest {
    @Test
    fun playBillingProductIdsMatchSpecAndPreviewOverrideTogglesPro() = runTest {
        assertEquals(
            setOf("glossmark_pro_monthly", "glossmark_pro_yearly", "glossmark_pro_lifetime"),
            ProPlanTier.entries.map { it.productId }.toSet(),
        )
        assertEquals(listOf(BillingProducts.PRO_MONTHLY, BillingProducts.PRO_YEARLY), BillingProducts.SUBS_IDS)

        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = PreferencesRepository(context)
        val billing = PlayBillingRepository(context, prefs)

        billing.entitlementState.test {
            val initial = awaitItem()
            assertFalse(initial.isProUnlocked)

            billing.setDebugPreviewOverride(true)
            val unlocked = expectMostRecentItem()
            if (!unlocked.isProUnlocked) {
                val next = awaitItem()
                assertTrue(next.isProUnlocked)
            }
            cancelAndIgnoreRemainingEvents()
        }
        prefs.setProPreviewEnabled(false)
        billing.setDebugPreviewOverride(false)
    }

    @Test
    fun aiAnalyzerFallsBackDeterministicallyWhenOfflineOrUnprovisioned() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val analyzer = FirebaseWalkaroundAiAnalyzer(context)
        val inspection = VehicleInspection.starterWalkaround().copy(
            readings = mapOf(
                VehicleZone.HOOD to PanelReading(VehicleZone.HOOD, 2.6),
            ),
        )

        val result = analyzer.analyzePhotos(
            photoUris = emptyList(),
            inspection = inspection,
            selectedZone = VehicleZone.HOOD,
        )

        assertTrue(result.sourceLabel.contains("Offline Estimator Preview"))
        assertTrue(result.damageTags.isNotEmpty())
        assertTrue(result.clearcoatCaution.contains("3.0 mil"))
        assertTrue(result.estimatedHours >= 3.5)
    }
}
