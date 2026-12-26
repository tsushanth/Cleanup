package com.kreativekoala.cleanup.notify

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.hilt.work.HiltWorker
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.kreativekoala.cleanup.MainActivity
import com.kreativekoala.cleanup.R
import com.kreativekoala.cleanup.data.model.PhotoAsset
import com.kreativekoala.cleanup.domain.service.MediaAccessHelper
import com.kreativekoala.cleanup.domain.service.PermissionHelper
import com.kreativekoala.cleanup.domain.service.PhotoAnalysisService
import com.kreativekoala.cleanup.feedback.RatingCounters
import com.kreativekoala.cleanup.util.ByteFormatter
import com.kreativekoala.usersignal.LifecycleEvent
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.util.Calendar
import java.util.concurrent.TimeUnit

/**
 * Monthly cleanup reminder (owner Yes 2026-12-25; wording proposed 2026-12-25, awaiting owner OK).
 *
 * - Offered once on Home after the first finished cleanup; "Turn on" asks Android 13+ for the notification permission.
 * - A periodic worker (every 4 h, battery not low) checks: weekend, 10:00-17:59 local, 30+ days since the last notice and 14+
 *   days since the last cleanup. Only then it reads the photo list, with the access the app ALREADY has (READ_MEDIA_IMAGES /
 *   READ_EXTERNAL_STORAGE if granted, else the folder the user picked); no new permission. With neither, it posts nothing.
 * - It counts new screenshots plus new exact duplicates (same size, then SHA-256, as the in-app scan) added since the last
 *   cleanup, and posts "{N} new photos to review" / "{size} of screenshots and duplicates since your last cleanup." when N >= 10.
 * - VISIBILITY_PRIVATE. Tap opens the Photos cleanup on the tab with most to review. Off switch: Settings > Monthly cleanup reminder.
 * - Events via the existing id-free counters ([NotifEvents]); no counts, sizes or file data are sent.
 */
object MonthlyCleanupRules {
    const val MIN_ITEMS = 10
    const val MIN_DAYS_BETWEEN_NOTICES = 30
    const val MIN_DAYS_SINCE_CLEANUP = 14
    const val START_HOUR = 10
    const val END_HOUR = 18 // exclusive
    private const val DAY_MS = 86_400_000L

    fun inWindow(dayOfWeek: Int, hour: Int) =
        (dayOfWeek == Calendar.SATURDAY || dayOfWeek == Calendar.SUNDAY) && hour in START_HOUR until END_HOUR

    /** Cheap checks before any media is read. */
    fun timeToCheck(enabled: Boolean, permitted: Boolean, dayOfWeek: Int, hour: Int, nowMs: Long, lastNoticeMs: Long, lastCleanupMs: Long): Boolean =
        enabled && permitted && inWindow(dayOfWeek, hour) &&
            nowMs - lastNoticeMs >= MIN_DAYS_BETWEEN_NOTICES * DAY_MS &&
            nowMs - lastCleanupMs >= MIN_DAYS_SINCE_CLEANUP * DAY_MS

    fun isScreenshot(p: PhotoAsset): Boolean =
        p.displayName.lowercase().contains("screenshot") || p.relativePath.lowercase().contains("screenshot")

    /** Photos worth hashing: every photo whose file size equals that of a photo added after [sinceSec] (exact duplicates share a size). */
    fun duplicateCandidates(all: List<PhotoAsset>, sinceSec: Long): List<PhotoAsset> {
        val newSizes = all.filter { it.dateAdded > sinceSec && it.fileSize > 1000 }.map { it.fileSize }.toSet()
        if (newSizes.isEmpty()) return emptyList()
        val bySize = all.filter { it.fileSize in newSizes }.groupBy { it.fileSize }
        return bySize.values.filter { it.size >= 2 }.flatten()
    }

    /** New items to review: new screenshots plus new duplicates (never the kept original), each counted once. */
    fun newItems(all: List<PhotoAsset>, duplicateGroups: List<List<PhotoAsset>>, sinceSec: Long): List<PhotoAsset> {
        val out = LinkedHashMap<Long, PhotoAsset>()
        all.filter { it.dateAdded > sinceSec && isScreenshot(it) }.forEach { out[it.id] = it }
        for (g in duplicateGroups) {
            g.sortedBy { it.dateTaken }.drop(1).filter { it.dateAdded > sinceSec }.forEach { out[it.id] = it }
        }
        return out.values.toList()
    }

    fun shouldPost(count: Int, minItems: Int = MIN_ITEMS) = count >= minItems

    /** Photos tab to open: 0 = duplicates, 2 = screenshots (PhotosCleanupScreen order). */
    fun tabFor(screenshots: Int, duplicates: Int) = if (screenshots >= duplicates) 2 else 0

    fun shouldOffer(cleanupDone: Boolean, offerDone: Boolean, enabled: Boolean) = cleanupDone && !offerDone && !enabled
}

class MonthlyCleanupPrefs(private val prefs: SharedPreferences) {
    constructor(c: Context) : this(c.getSharedPreferences("monthly_cleanup_notif", Context.MODE_PRIVATE))

    var enabled: Boolean
        get() = prefs.getBoolean("enabled", false)
        set(v) { prefs.edit().putBoolean("enabled", v).apply() }
    var offerDone: Boolean
        get() = prefs.getBoolean("offer_done", false)
        set(v) { prefs.edit().putBoolean("offer_done", v).apply() }
    var cleanupDone: Boolean
        get() = prefs.getBoolean("cleanup_done", false)
        set(v) { prefs.edit().putBoolean("cleanup_done", v).apply() }
    var lastCleanupMs: Long
        get() = prefs.getLong("last_cleanup_ms", 0L)
        set(v) { prefs.edit().putLong("last_cleanup_ms", v).apply() }
    var lastNoticeMs: Long
        get() = prefs.getLong("last_notice_ms", 0L)
        set(v) { prefs.edit().putLong("last_notice_ms", v).apply() }
}

object MonthlyCleanup {
    const val KIND = "monthly_cleanup"
    const val EXTRA_NOTIF_KIND = "com.kreativekoala.cleanup.NOTIF_KIND"
    const val EXTRA_TAB = "com.kreativekoala.cleanup.NOTIF_TAB"
    private const val CHANNEL = "monthly_cleanup"
    private const val NOTIF_ID = 7301
    private const val WORK = "MonthlyCleanupCheck"

    fun needsRuntimePermission(c: Context) = Build.VERSION.SDK_INT >= 33 &&
        ContextCompat.checkSelfPermission(c, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED

    fun canPost(c: Context) = !needsRuntimePermission(c) && NotificationManagerCompat.from(c).areNotificationsEnabled()

    /** A cleanup removed something (the app-level success moment). */
    fun onCleanupFinished(c: Context) {
        val p = MonthlyCleanupPrefs(c)
        p.lastCleanupMs = System.currentTimeMillis()
        p.cleanupDone = true
    }

    fun setEnabled(c: Context, on: Boolean) {
        val p = MonthlyCleanupPrefs(c)
        p.enabled = on
        p.offerDone = true
        if (on && p.lastCleanupMs == 0L) p.lastCleanupMs = System.currentTimeMillis()
        NotifEvents.setting(on)
        ensureScheduled(c)
    }

    /** App start and switch changes: keep the periodic check only while the reminder is on. */
    fun ensureScheduled(c: Context) {
        try {
            val wm = WorkManager.getInstance(c)
            if (MonthlyCleanupPrefs(c).enabled) {
                wm.enqueueUniquePeriodicWork(
                    WORK, ExistingPeriodicWorkPolicy.KEEP,
                    PeriodicWorkRequestBuilder<MonthlyCleanupWorker>(4, TimeUnit.HOURS)
                        .setConstraints(Constraints.Builder().setRequiresBatteryNotLow(true).build())
                        .build()
                )
            } else wm.cancelUniqueWork(WORK)
        } catch (_: Throwable) {
        }
    }

    /** Debug builds only (phone tests): one check in ~15 s, skipping the weekend/day gaps and using a 1-item threshold over 90 days. */
    fun runDebugCheck(c: Context) {
        WorkManager.getInstance(c).enqueue(
            OneTimeWorkRequestBuilder<MonthlyCleanupWorker>()
                .setInitialDelay(15, TimeUnit.SECONDS)
                .setInputData(workDataOf(MonthlyCleanupWorker.KEY_DEBUG_FORCE to true))
                .build()
        )
    }

    fun post(c: Context, count: Int, bytes: Long, tab: Int) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            c.getSystemService(NotificationManager::class.java)?.createNotificationChannel(
                NotificationChannel(CHANNEL, c.getString(R.string.notif_cleanup_setting), NotificationManager.IMPORTANCE_DEFAULT)
            )
        }
        val open = Intent(c, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            .putExtra(EXTRA_NOTIF_KIND, KIND)
            .putExtra(EXTRA_TAB, tab)
        val pi = PendingIntent.getActivity(c, NOTIF_ID, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val n = NotificationCompat.Builder(c, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_cleanup)
            .setContentTitle(c.resources.getQuantityString(R.plurals.notif_cleanup_title, count, count))
            .setContentText(c.getString(R.string.notif_cleanup_body, ByteFormatter.format(bytes)))
            .setAutoCancel(true)
            .setContentIntent(pi)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .build()
        @Suppress("MissingPermission") // canPost checked by the caller
        NotificationManagerCompat.from(c).notify(NOTIF_ID, n)
        NotifEvents.shown(KIND)
    }

    /** MainActivity: the Photos tab to open when this launch came from the notice (logs notif_opened once), else null. */
    fun consumeLaunch(intent: Intent?): Int? {
        val kind = intent?.getStringExtra(EXTRA_NOTIF_KIND) ?: return null
        intent.removeExtra(EXTRA_NOTIF_KIND)
        if (kind != KIND) return null
        NotifEvents.opened(KIND)
        return intent.getIntExtra(EXTRA_TAB, 0)
    }
}

@HiltWorker
class MonthlyCleanupWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val permissionHelper: PermissionHelper,
    private val mediaAccessHelper: MediaAccessHelper,
    private val photoAnalysis: PhotoAnalysisService,
) : CoroutineWorker(appContext, params) {

    companion object { const val KEY_DEBUG_FORCE = "debug_force_monthly_cleanup" }

    override suspend fun doWork(): Result {
        try {
            val c = applicationContext
            val p = MonthlyCleanupPrefs(c)
            val force = com.kreativekoala.cleanup.BuildConfig.DEBUG && inputData.getBoolean(KEY_DEBUG_FORCE, false)
            val now = System.currentTimeMillis()
            val cal = Calendar.getInstance()
            val due = if (force) p.enabled && MonthlyCleanup.canPost(c) else MonthlyCleanupRules.timeToCheck(
                p.enabled, MonthlyCleanup.canPost(c), cal.get(Calendar.DAY_OF_WEEK), cal.get(Calendar.HOUR_OF_DAY),
                now, p.lastNoticeMs, p.lastCleanupMs,
            )
            if (!due) return Result.success()

            // Only access the app already has: media permission, else the folder the user picked. Nothing else.
            val photos: List<PhotoAsset> = when {
                permissionHelper.hasMediaPermission() -> mediaAccessHelper.loadAllPhotosFromMediaStore()
                mediaAccessHelper.hasFolderAccess() -> mediaAccessHelper.getSavedFolderUri()?.let { mediaAccessHelper.loadPhotosFromFolder(it) } ?: emptyList()
                else -> return Result.success()
            }
            val sinceSec = (if (force) now - 90L * 86_400_000L else p.lastCleanupMs) / 1000L
            val candidates = MonthlyCleanupRules.duplicateCandidates(photos, sinceSec)
            val groups = if (candidates.isEmpty()) emptyList() else photoAnalysis.findDuplicates(candidates).groups.map { it.photos }
            val items = MonthlyCleanupRules.newItems(photos, groups, sinceSec)
            if (!MonthlyCleanupRules.shouldPost(items.size, if (force) 1 else MonthlyCleanupRules.MIN_ITEMS)) return Result.success()
            val shots = items.count { MonthlyCleanupRules.isScreenshot(it) }
            MonthlyCleanup.post(c, items.size, items.sumOf { it.fileSize }, MonthlyCleanupRules.tabFor(shots, items.size - shots))
            p.lastNoticeMs = now
        } catch (e: Throwable) {
            android.util.Log.w("MonthlyCleanup", "check failed: ${e.javaClass.simpleName}")
        }
        return Result.success()
    }
}

/** notif_shown/opened {kind}, notif_permission {result, source}, notif_setting {enabled} as id-free counters (label folded into the trigger). */
object NotifEvents {
    val SOURCES = setOf("home_offer", "settings")

    fun triggerShown(kind: String) = "notif_shown_$kind"
    fun triggerOpened(kind: String) = "notif_opened_$kind"
    fun triggerPermission(granted: Boolean, source: String) =
        "notif_permission_${if (granted) "granted" else "denied"}_${if (source in SOURCES) source else "other"}"
    fun triggerSetting(enabled: Boolean) = "notif_setting_${if (enabled) "on" else "off"}"

    fun shown(kind: String) = RatingCounters.count(triggerShown(kind), LifecycleEvent.SHOWN)
    fun opened(kind: String) = RatingCounters.count(triggerOpened(kind), LifecycleEvent.ANSWERED)
    fun permission(granted: Boolean, source: String) = RatingCounters.count(triggerPermission(granted, source), LifecycleEvent.ANSWERED)
    fun setting(enabled: Boolean) = RatingCounters.count(triggerSetting(enabled), LifecycleEvent.ANSWERED)
}
