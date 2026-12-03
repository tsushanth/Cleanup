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

    /** [removed] items are gone. Zero means the cleanup the user asked for failed, so RatingKit stays quiet for a while. */
    fun report(removed: Int, onNothingRemoved: () -> Unit = RatingKit::reportError) {
        if (removed > 0) _pending.value = true else onNothingRemoved()
    }

    /** True exactly once for each waiting success. */
    fun consume(): Boolean = _pending.compareAndSet(expect = true, update = false)
}
