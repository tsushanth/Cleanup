package com.kreativekoala.cleanup.util

import com.kreativekoala.cleanup.RATING_CONFIG
import com.kreativekoala.ratingkit.RatingPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CleanupMomentsTest {
    private val now = 1_800_000_000_000L

    @Test fun aPurchaseIsPassedOnExactlyOnce() {
        assertFalse(CleanupMoments.consumePurchase())
        CleanupMoments.purchased()
        assertTrue(CleanupMoments.consumePurchase())
        assertFalse(CleanupMoments.consumePurchase())
    }

    @Test fun twoCleanupsOnDayZeroMayAsk() {
        val state = RatingPolicy.State(firstOpenAt = now - 60_000, moments = 2)
        assertEquals(RatingPolicy.Decision.Ask, RatingPolicy.decide(state, now, RATING_CONFIG, RatingPolicy.Trigger.MOMENT))
    }

    @Test fun aPurchaseOnDayZeroMayAskWithoutMoments() {
        val state = RatingPolicy.State(firstOpenAt = now - 60_000, moments = 0)
        assertEquals(RatingPolicy.Decision.Ask, RatingPolicy.decide(state, now, RATING_CONFIG, RatingPolicy.Trigger.PURCHASE))
    }

    @Test fun frequencyLimitsStayTheLibraryDefaults() {
        val d = RatingPolicy.Config()
        assertEquals(d.maxAttempts, RATING_CONFIG.maxAttempts)
        assertEquals(d.gapsDays, RATING_CONFIG.gapsDays)
        assertEquals(d.minMoments, RATING_CONFIG.minMoments)
    }
}
