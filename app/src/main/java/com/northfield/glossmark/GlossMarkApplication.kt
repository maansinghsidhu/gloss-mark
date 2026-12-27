package com.northfield.glossmark

import android.app.Application
import com.northfield.glossmark.data.ai.FirebaseWalkaroundAiAnalyzer
import com.northfield.glossmark.data.ai.WalkaroundAiAnalyzer
import com.northfield.glossmark.data.billing.BillingRepository
import com.northfield.glossmark.data.billing.PlayBillingRepository
import com.northfield.glossmark.data.cloud.CloudSyncRepository
import com.northfield.glossmark.data.cloud.FirebaseTenantCloudSyncRepository
import com.northfield.glossmark.data.local.GlossMarkDatabase
import com.northfield.glossmark.data.local.InspectionRepository
import com.northfield.glossmark.data.local.PreferencesRepository

class GlossMarkApplication : Application() {
    lateinit var database: GlossMarkDatabase
        private set
    lateinit var preferencesRepository: PreferencesRepository
        private set
    lateinit var inspectionRepository: InspectionRepository
        private set
    lateinit var billingRepository: BillingRepository
        private set
    lateinit var aiAnalyzer: WalkaroundAiAnalyzer
        private set
    lateinit var cloudSyncRepository: CloudSyncRepository
        private set

    override fun onCreate() {
        super.onCreate()
        database = GlossMarkDatabase.getInstance(this)
        preferencesRepository = PreferencesRepository(this)
        inspectionRepository = InspectionRepository(database.inspectionDao())
        billingRepository = PlayBillingRepository(this, preferencesRepository).apply {
            startConnection()
        }
        aiAnalyzer = FirebaseWalkaroundAiAnalyzer(this)
        cloudSyncRepository = FirebaseTenantCloudSyncRepository(
            context = this,
            inspectionRepository = inspectionRepository,
            preferencesRepository = preferencesRepository,
        )
    }
}
