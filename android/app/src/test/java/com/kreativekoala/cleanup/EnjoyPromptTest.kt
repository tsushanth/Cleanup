package com.kreativekoala.cleanup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** "Enjoying <App>?" is offered only from calm-moment code paths, never mid-task, onboarding or paywall. */
class EnjoyPromptTest {
    private val src = File("src/main/java/com/kreativekoala/cleanup")

    @Test fun offeredOnlyFromCalmMoments() {
        val callers = src.walkTopDown().filter { it.extension == "kt" && it.name != "EnjoyPrompt.kt" }
            .filter { it.readText().contains("EnjoyPrompt.maybeShow") }.map { it.name }.toSet()
        assertEquals(setOf("MainActivity.kt"), callers)
        val forbidden = listOf<String>("OnboardingScreen.kt", "PaywallScreen.kt", "ArchivePaywallScreen.kt", "PhotosCleanupViewModel.kt")
        src.walkTopDown().filter { it.name in forbidden }.forEach { assertFalse(it.name, it.readText().contains("Enjoy")) }
    }

    @Test fun placementsAreValidIds() {
        for (p in listOf(EnjoyPrompt.PLACEMENT_AFTER_CLEANUP, EnjoyPrompt.PLACEMENT_HOME)) {
            assertTrue(p, Regex("[a-z0-9_]{1,40}").matches(p))
        }
    }

    /** Every finished cleanup records the Enjoy success, after the review ask had its turn, then offers it on the result. */
    @Test fun eachCleanupRecordsASuccessThenOffers() {
        val main = File(src, "MainActivity.kt").readText()
        val track = main.indexOf("RatingKit.trackAction(activity)")
        val record = main.indexOf("EnjoyPrompt.recordSuccess(activity)")
        val show = main.indexOf("EnjoyPrompt.maybeShow(activity, EnjoyPrompt.PLACEMENT_AFTER_CLEANUP)")
        assertTrue(track in 0 until record && record < show)
    }

    /** The library owns eligibility: no app-side thresholds. */
    @Test fun noAppSideEligibilityOverride() {
        val glue = File(src, "EnjoyPrompt.kt").readText()
        for (k in listOf("minSuccesses", "minDistinctDays", "totalSuccesses")) assertFalse(k, glue.contains("$k ="))
    }
}
