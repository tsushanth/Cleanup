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
        CleanupMoments.report(3) { errors++ }
        assertTrue(CleanupMoments.pending.value)
        assertTrue(CleanupMoments.consume())
        assertFalse(CleanupMoments.consume())
        assertEquals(0, errors)
    }

    @Test fun aCleanupThatRemovedNothingIsAnErrorNotASuccess() {
        CleanupMoments.report(0) { errors++ }
        assertFalse(CleanupMoments.pending.value)
        assertEquals(1, errors)
    }
}
