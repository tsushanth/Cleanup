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
        // Device facts on every UserSignalKit answer and counter (robot filtering, owner 2026-12-25). Evaluated on the sender's thread.
        com.kreativekoala.usersignal.WireExtras.supplier = { com.kreativekoala.ratingkit.DeviceTags.fields(this) }
        // Crashes and handled failures (never file names, paths or photo data: see FailureRedactor) go to our own reporter.
        FailureReporter.init(this, "smartspace-android", "afr_66624d86b91ce77a32d77265d6299279", BuildConfig.VERSION_NAME)
        ByteFormatter.init(this)
        // The app has no analytics service: review events go to the device log only (adb logcat -s RatingEvents).
        RatingKit.setEventListener { Log.i("RatingEvents", "${it.analyticsName} ${it.analyticsParams}") }
        RatingKit.init(this, appId = "smartspace", config = RATING_CONFIG)
        // "Update available / What's new" card (RatingKit-Android :whatsnew): one background feed fetch, silent on failure.
        com.kreativekoala.whatsnew.WhatsNew.init(this)
        // "Enjoying SmartSpace?" Yes/No (RatingKit-Android :enjoy). Feedback for us only; never gates the review card.
        EnjoyPrompt.init(this)
        // Review card and "Enjoying?" events as id-free daily counters (app_lifecycle.prompt_counters): is the card ever reached?
        com.kreativekoala.cleanup.feedback.RatingCounters.init(this)
        // First open and first core action (a cleanup that removed something) as two once-per-install, id-free counters (Activation.kt, dashboard row 26).
        com.kreativekoala.cleanup.feedback.Activation.start(this)
        // Feature use (each cleanup screen opened / finished, vault, compression, paywall) as id-free daily counters (FeatureEvents.kt, dashboard row 31).
        com.kreativekoala.cleanup.feedback.FeatureEvents.init(this)
        billingManager.initialize()
    }
}

/**
 * Review card: the first cleanup that removed something, on any day (owner, 2026-12-23: ask at the first success), instead of the
 * library's 2 moments / 2 days: 5 free cleanups are often used on day 1, after which only paying users could reach the card (rating
 * audit 2026-12-22). A purchase also counts (RatingKit.trackPurchase). Gaps (60, then 120 days), 3 lifetime asks and the error quiet
 * period stay the defaults.
 */
val RATING_CONFIG = com.kreativekoala.ratingkit.RatingPolicy.Config(minMoments = 1, minDaysSinceFirstOpen = 0)
