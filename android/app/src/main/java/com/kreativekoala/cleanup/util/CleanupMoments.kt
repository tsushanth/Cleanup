package com.kreativekoala.cleanup.util

import com.kreativekoala.ratingkit.RatingKit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * A cleanup that really removed something. ViewModels report it; the app-level effect in MainActivity tells RatingKit
 * once the result has been on screen for a moment. RatingKit alone decides whether Play is then asked for a review.
 */
object CleanupMoments {
    private val _pending = MutableStateFlow(false)
    val pending: StateFlow<Boolean> = _pending.asStateFlow()

    /**
     * [removed] items are gone. Zero is a harmless no-op (the files were already gone, nothing was left to remove), not
     * a failure: it is neither a success nor an error, so it does not start RatingKit's 2 hour quiet period.
     */
    fun report(removed: Int) {
        if (removed > 0) _pending.value = true
        if (removed > 0) com.kreativekoala.cleanup.feedback.Activation.coreDone()
    }

    /** The cleanup the user asked for failed outright (the system refused it), so RatingKit stays quiet for a while. */
    fun failed(onFailure: () -> Unit = RatingKit::reportError) = onFailure()

    /** True exactly once for each waiting success. */
    fun consume(): Boolean = _pending.compareAndSet(expect = true, update = false)

    private val _purchasePending = MutableStateFlow(false)
    val purchasePending: StateFlow<Boolean> = _purchasePending.asStateFlow()

    /**
     * A purchase went through (Play reported PURCHASED). The app-level effect passes it to RatingKit.trackPurchase once the
     * paywall has closed and the screen behind it has settled, so a paying user can reach the card even after the free
     * cleanups are used up.
     */
    fun purchased() {
        _purchasePending.value = true
    }

    /** True exactly once for each waiting purchase. */
    fun consumePurchase(): Boolean = _purchasePending.compareAndSet(expect = true, update = false)
}
