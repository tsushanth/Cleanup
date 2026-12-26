package com.kreativekoala.cleanup.feedback

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FeatureEventsTest {
    private class MapStore : Activation.Store {
        val m = mutableMapOf<String, String>()
        override fun get(key: String) = m[key]
        override fun put(key: String, value: String) { m[key] = value }
    }

    private val any = FeatureEvents.STEPS.first()

    @Test fun knownStepsMapToStepPrefixedTriggers() {
        for (s in FeatureEvents.STEPS) assertEquals("step.$s", FeatureEvents.trigger(s))
    }

    @Test fun unknownStepsAreDropped() {
        assertNull(FeatureEvents.trigger("my_document.pdf"))
        assertNull(FeatureEvents.trigger(""))
        val sent = mutableListOf<String>()
        FeatureEvents.Tracker(MapStore(), FeatureEvents.STEPS, { "2026-12-26" }) { sent += it; true }.step("free text")
        assertEquals(emptyList<String>(), sent)
    }

    @Test fun triggersFitTheServerRule() {
        // app_lifecycle ingest: ^[A-Za-z0-9][A-Za-z0-9_.-]{0,47}$, with room for the ".robot" / ".prtest" tag.
        val rule = Regex("^[A-Za-z0-9][A-Za-z0-9_.-]{0,40}$")
        for (s in FeatureEvents.STEPS) assertTrue(s, rule.matches(FeatureEvents.trigger(s)!!))
    }

    @Test fun eachStepOncePerDay() {
        val store = MapStore(); val sent = mutableListOf<String>(); var day = "2026-12-26"
        val t = FeatureEvents.Tracker(store, FeatureEvents.STEPS, { day }) { sent += it; true }
        t.step(any); t.step(any)
        day = "2026-12-27"; t.step(any)
        assertEquals(listOf("step.$any", "step.$any"), sent)
    }

    @Test fun failedSendRetriesSameDayOnly() {
        val store = MapStore(); val sent = mutableListOf<String>(); var online = false; var day = "2026-12-26"
        val t = FeatureEvents.Tracker(store, FeatureEvents.STEPS, { day }) { if (online) { sent += it; true } else false }
        t.step(any)
        online = true; t.flush()
        assertEquals(listOf("step.$any"), sent)
        online = false; day = "2026-12-27"; t.step(any)
        online = true; day = "2026-12-28"; t.flush()
        assertEquals(listOf("step.$any"), sent) // the 27th's failed send is dropped, not sent under the 28th
    }

    @Test fun stepListIsComplete() {
        assertEquals(setOf("opened_photos", "opened_videos", "opened_contacts", "opened_vault", "opened_apk_cleanup", "opened_download_cleanup", "opened_notification_manager", "opened_email_cleanup", "cleanup_done_photos", "cleanup_done_videos", "cleanup_done_contacts", "contacts_merged", "cleanup_done_apk", "cleanup_done_downloads", "videos_compressed", "vault_added", "vault_restored", "notif_app_settings", "paywall_shown"), FeatureEvents.STEPS)
    }

    @Test fun featureRoutesMapToOpenedSteps() {
        val routes = listOf(
            com.kreativekoala.cleanup.navigation.Screen.Photos.route + "?tab={tab}",
            com.kreativekoala.cleanup.navigation.Screen.Videos.route + "?tab={tab}",
            com.kreativekoala.cleanup.navigation.Screen.Contacts.route,
            com.kreativekoala.cleanup.navigation.Screen.Vault.route,
            com.kreativekoala.cleanup.navigation.Screen.ApkCleanup.route,
            com.kreativekoala.cleanup.navigation.Screen.DownloadCleanup.route,
            com.kreativekoala.cleanup.navigation.Screen.NotificationManager.route,
            com.kreativekoala.cleanup.navigation.Screen.EmailCleanup.route,
        )
        for (r in routes) assertTrue(r, FeatureEvents.trigger(FeatureEvents.openedStep(r)) != null)
        // Home and Settings are not feature screens.
        assertNull(FeatureEvents.trigger(FeatureEvents.openedStep(com.kreativekoala.cleanup.navigation.Screen.Home.route)))
        assertNull(FeatureEvents.trigger(FeatureEvents.openedStep(com.kreativekoala.cleanup.navigation.Screen.Settings.route)))
    }
}
