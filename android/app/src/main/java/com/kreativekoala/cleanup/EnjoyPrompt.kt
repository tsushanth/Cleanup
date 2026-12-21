package com.kreativekoala.cleanup

import android.app.Activity
import android.app.Application
import android.util.Log
import com.kreativekoala.enjoy.Enjoy
import com.kreativekoala.enjoy.HttpSink

/**
 * App glue for "Enjoying SmartSpace?" (RatingKit-Android `:enjoy`). The module owns eligibility (3 finished cleanups on 3
 * different days, or 5 in total; once per install; never after an answer or two dismissals) and keeps apart from the Play
 * review ask and the WhatsNew card (one prompt per session).
 *
 * Successes are the same moments RatingKit counts (a cleanup that really removed something). The question is offered only on
 * calm screens: the cleanup result, right after RatingKit was told about it, and Home after the WhatsNew check. The answer
 * never decides whether Play's review card shows. Answers go to https://kreativekoala.llc/api/feedback (HttpSink): package,
 * version, locale, answer, optional text, placement. Data safety already declares app interactions and other user-generated
 * content (optional, analytics).
 */
object EnjoyPrompt {
    const val PLACEMENT_AFTER_CLEANUP = "after_cleanup"
    const val PLACEMENT_HOME = "home"

    fun init(app: Application) {
        Enjoy.init(app, Enjoy.Config(appName = app.getString(R.string.app_name), sink = HttpSink(), replyEmail = "support@kreativekoala.llc"))
        // No analytics service in this app: events go to the device log only (adb logcat -s EnjoyEvents).
        Enjoy.setEventListener { name, params -> Log.i("EnjoyEvents", "$name $params") }
    }

    fun recordSuccess(activity: Activity?) {
        activity?.let { Enjoy.recordSuccess(it) }
    }

    fun maybeShow(activity: Activity?, placement: String) {
        activity?.let { Enjoy.maybeShow(it, placement) }
    }
}
