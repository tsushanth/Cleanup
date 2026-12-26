package com.kreativekoala.cleanup.notify

import android.net.Uri
import com.kreativekoala.cleanup.data.model.PhotoAsset
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class MonthlyCleanupRulesTest {
    private val day = 86_400_000L
    private val now = 100L * day

    private fun check(
        enabled: Boolean = true,
        permitted: Boolean = true,
        dow: Int = Calendar.SATURDAY,
        hour: Int = 11,
        lastNotice: Long = now - 30 * day,
        lastCleanup: Long = now - 14 * day,
    ) = MonthlyCleanupRules.timeToCheck(enabled, permitted, dow, hour, now, lastNotice, lastCleanup)

    @Test fun weekendDaytimeOnly() {
        assertTrue(check())
        assertTrue(check(dow = Calendar.SUNDAY, hour = 17))
        assertFalse(check(dow = Calendar.FRIDAY))
        assertFalse(check(hour = 9))
        assertFalse(check(hour = 18))
    }

    @Test fun atMostOnceAMonthAndNotRightAfterACleanup() {
        assertFalse(check(lastNotice = now - 29 * day))
        assertFalse(check(lastCleanup = now - 13 * day))
        assertTrue(check(lastNotice = 0L, lastCleanup = 0L))
    }

    @Test fun switchAndPermission() {
        assertFalse(check(enabled = false))
        assertFalse(check(permitted = false))
    }

    private val uri: Uri = Uri.EMPTY
    private fun photo(id: Long, added: Long, size: Long, name: String = "IMG_$id.jpg", path: String = "DCIM/Camera/", taken: Long = added * 1000) =
        PhotoAsset(id, uri, added, taken, size, 100, 100, name, "image/jpeg", path)

    @Test fun screenshotsAreRecognised() {
        assertTrue(MonthlyCleanupRules.isScreenshot(photo(1, 0, 5000, name = "Screenshot_2026.png")))
        assertTrue(MonthlyCleanupRules.isScreenshot(photo(1, 0, 5000, path = "Pictures/Screenshots/")))
        assertFalse(MonthlyCleanupRules.isScreenshot(photo(1, 0, 5000)))
    }

    @Test fun duplicateCandidatesShareASizeWithANewPhoto() {
        val since = 1000L
        val all = listOf(
            photo(1, 500, 5000), photo(2, 1500, 5000), // old + new same size
            photo(3, 1600, 7000),                    // new, unique size
            photo(4, 400, 9000), photo(5, 450, 9000), // old pair, no new one
        )
        assertEquals(setOf(1L, 2L), MonthlyCleanupRules.duplicateCandidates(all, since).map { it.id }.toSet())
    }

    @Test fun newItemsCountScreenshotsAndNewDuplicatesOnce() {
        val since = 1000L
        val orig = photo(1, 500, 5000)
        val dupNew = photo(2, 1500, 5000)
        val shotNew = photo(3, 1600, 7000, name = "Screenshot_1.png")
        val shotOld = photo(4, 600, 8000, name = "Screenshot_0.png")
        val shotDup = photo(5, 1700, 7000, name = "Screenshot_1(1).png")
        val all = listOf(orig, dupNew, shotNew, shotOld, shotDup)
        val groups = listOf(listOf(orig, dupNew), listOf(shotNew, shotDup))
        val items = MonthlyCleanupRules.newItems(all, groups, since)
        // Original (1) and old screenshot (4) are never counted; 5 is both a screenshot and a duplicate but counted once.
        assertEquals(setOf(2L, 3L, 5L), items.map { it.id }.toSet())
    }

    @Test fun thresholdAndTab() {
        assertFalse(MonthlyCleanupRules.shouldPost(9))
        assertTrue(MonthlyCleanupRules.shouldPost(10))
        assertTrue(MonthlyCleanupRules.shouldPost(1, minItems = 1))
        assertEquals(2, MonthlyCleanupRules.tabFor(screenshots = 5, duplicates = 3))
        assertEquals(0, MonthlyCleanupRules.tabFor(screenshots = 1, duplicates = 3))
    }

    @Test fun offerOnlyAfterACleanupAndOnce() {
        assertTrue(MonthlyCleanupRules.shouldOffer(cleanupDone = true, offerDone = false, enabled = false))
        assertFalse(MonthlyCleanupRules.shouldOffer(cleanupDone = false, offerDone = false, enabled = false))
        assertFalse(MonthlyCleanupRules.shouldOffer(cleanupDone = true, offerDone = true, enabled = false))
        assertFalse(MonthlyCleanupRules.shouldOffer(cleanupDone = true, offerDone = false, enabled = true))
    }

    @Test fun eventTriggersFitTheServer() {
        listOf(
            NotifEvents.triggerShown(MonthlyCleanup.KIND), NotifEvents.triggerOpened(MonthlyCleanup.KIND),
            NotifEvents.triggerPermission(true, "home_offer"), NotifEvents.triggerPermission(false, "settings"),
            NotifEvents.triggerSetting(true), NotifEvents.triggerSetting(false),
        ).forEach { assertTrue(it, Regex("^[A-Za-z0-9][A-Za-z0-9_.-]{0,47}$").matches("$it.robot_maybe")) }
    }
}
