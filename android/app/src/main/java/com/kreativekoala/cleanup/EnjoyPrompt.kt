package com.kreativekoala.cleanup

import android.app.Activity
import android.app.Application
import com.kreativekoala.enjoy.Enjoy
import com.kreativekoala.enjoy.HttpSink

/**
 * App glue for "Enjoying SmartSpace?" (RatingKit-Android `:enjoy`). The module owns eligibility, with no app-side override:
 * offered after any completed action from the first one, only in a session where a success was recorded, at most once per
 * session; after Yes it waits 14 days, after No 3 days, after a dismissal until the next session. It keeps apart from the Play
 * review ask and the WhatsNew card (one prompt per session).
 *
 * Successes are the same moments RatingKit counts (a cleanup that really removed something). The question is offered only on
 * calm screens: the cleanup result, right after RatingKit was told about it, and Home after the WhatsNew check (Home shows it
 * only after a cleanup earlier in the same session: the library needs a success this session). The answer
 * never decides whether Play's review card shows. Answers go to https://kreativekoala.llc/api/feedback (HttpSink): package,
 * version, locale, answer, optional text, placement. Data safety already declares app interactions and other user-generated
 * content (optional, analytics).
 */
object EnjoyPrompt {
    const val PLACEMENT_AFTER_CLEANUP = "after_cleanup"
    const val PLACEMENT_HOME = "home"

    fun init(app: Application) {
        Enjoy.init(app, Enjoy.Config(appName = app.getString(R.string.app_name), sink = HttpSink(), replyEmail = "support@kreativekoala.llc"))
        // The one Enjoy event listener is set in feedback/RatingCounters.init (device log, adb logcat -s EnjoyEvents, plus the
        // id-free counters). Enjoy keeps only the last listener, so do not set another one here.
    }

    fun recordSuccess(activity: Activity?) {
        activity?.let { Enjoy.recordSuccess(it, "cleanup_done") }
    }

    fun maybeShow(activity: Activity?, placement: String) {
        activity?.let { Enjoy.maybeShow(it, placement) }
    }
}
