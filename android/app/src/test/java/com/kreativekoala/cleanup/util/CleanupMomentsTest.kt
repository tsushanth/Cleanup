package com.kreativekoala.cleanup.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class CleanupMomentsTest {
    private var errors = 0

    @Before fun drain() {
        CleanupMoments.consume()
        errors = 0
    }

    @Test fun aCleanupThatRemovedSomethingWaitsToBeCountedOnce() {
        CleanupMoments.report(3)
        assertTrue(CleanupMoments.pending.value)
        assertTrue(CleanupMoments.consume())
        assertFalse(CleanupMoments.consume())
    }

    /** A no-op must not start the 2 hour quiet period: report(0) never calls RatingKit.reportError (it has no hook to). */
    @Test fun aCleanupThatRemovedNothingIsNeitherASuccessNorAnError() {
        CleanupMoments.report(0)
        assertFalse(CleanupMoments.pending.value)
        assertFalse(CleanupMoments.consume())
    }

    @Test fun aFailedCleanupIsAnErrorNotASuccess() {
        CleanupMoments.failed { errors++ }
        assertFalse(CleanupMoments.pending.value)
        assertEquals(1, errors)
    }
}
