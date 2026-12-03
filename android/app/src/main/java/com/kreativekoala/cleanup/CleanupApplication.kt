package com.kreativekoala.cleanup

import android.app.Application
import android.util.Log
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.kreativekoala.cleanup.billing.BillingManager
import com.kreativekoala.cleanup.util.ByteFormatter
import com.kreativekoala.ratingkit.RatingKit
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class CleanupApplication : Application(), Configuration.Provider {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    @Inject
    lateinit var billingManager: BillingManager

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()
        ByteFormatter.init(this)
        // The app has no analytics service: review events go to the device log only (adb logcat -s RatingEvents).
        RatingKit.setEventListener { Log.i("RatingEvents", "${it.analyticsName} ${it.analyticsParams}") }
        RatingKit.init(this, appId = "smartspace")
        billingManager.initialize()
    }
}
