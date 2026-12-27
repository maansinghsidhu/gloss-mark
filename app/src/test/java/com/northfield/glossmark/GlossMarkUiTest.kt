package com.northfield.glossmark

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w412dp-h915dp-xhdpi")
class GlossMarkUiTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun resetProPreviewBeforeTest() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<GlossMarkApplication>()
        app.preferencesRepository.setProPreviewEnabled(false)
        app.billingRepository.setDebugPreviewOverride(false)
    }

    @Test
    fun coldStartWalkaroundAndMicrometerAlertFlowWorks() {
        composeRule.onNodeWithTag("vehicle_silhouette_canvas").assertIsDisplayed()
        composeRule.onNodeWithTag("rail_open_quote").assertIsDisplayed()

        composeRule.onNodeWithTag("zone_chip_ROOF").performScrollTo().performClick()
        composeRule.onNodeWithTag("add_pin_selected_zone").performScrollTo().performClick()

        // Step down repeatedly from default 4.1 mil on roof -> below 3.0 mil triggers thin alert
        repeat(14) {
            composeRule.onNodeWithTag("micrometer_step_down").performScrollTo().performClick()
            composeRule.waitForIdle()
        }
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("thin_clearcoat_alert").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("thin_clearcoat_alert").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun quoteCsvPreviewAndProPdfPreviewFlowWorks() {
        composeRule.onNodeWithTag("rail_open_quote").performClick()
        composeRule.onNodeWithTag("quote_total_text").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("export_csv_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("csv_preview_content").assertIsDisplayed()
        composeRule.onNodeWithText("Close").performClick()
        composeRule.onNodeWithTag("quote_back_button").performClick()

        // Enable Debug Pro Preview in Settings
        composeRule.onNodeWithTag("nav_settings_button").performClick()
        composeRule.onNodeWithTag("pro_preview_switch").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("GlossMark Pro Active").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("GlossMark Pro Active").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("settings_back_button").performClick()

        // Open Quote -> Branded PDF Preview Sheet
        composeRule.onNodeWithTag("rail_open_quote").performClick()
        composeRule.onNodeWithText("Preview & Sign PDF Certificate").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("open_pdf_preview_button").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("pdf_preview_sheet").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("pdf_preview_sheet").assertIsDisplayed()
    }
}
