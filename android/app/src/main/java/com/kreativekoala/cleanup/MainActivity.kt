package com.kreativekoala.cleanup

import android.app.Activity
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.kreativekoala.cleanup.navigation.BottomNavItem
import com.kreativekoala.cleanup.navigation.CleanupNavGraph
import com.kreativekoala.cleanup.navigation.Screen
import com.kreativekoala.cleanup.ui.theme.CleanupTheme
import com.kreativekoala.cleanup.util.CleanupMoments
import com.kreativekoala.ratingkit.RatingKit
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.delay

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {
    /** Photos tab to open after a tap on the monthly cleanup notice; CleanupApp navigates and clears it. */
    private val pendingPhotosTab = mutableStateOf<Int?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Records the first-open date only; it never asks. Not repeated on a recreate.
        if (savedInstanceState == null) RatingKit.trackAppOpen(this)
        // "What kept you away?" after 14+ days away (asked once, dismissible).
        if (savedInstanceState == null) com.kreativekoala.cleanup.feedback.ExitFeedback.onColdStart(this)

        com.kreativekoala.cleanup.notify.MonthlyCleanup.ensureScheduled(this)
        if (savedInstanceState == null) handleNotifIntent(intent)

        setContent {
            CleanupTheme {
                CleanupApp(pendingPhotosTab = pendingPhotosTab.value, onPhotosTabOpened = { pendingPhotosTab.value = null })
                AskForReviewAfterCleanup()
                com.kreativekoala.cleanup.feedback.ExitFeedbackHost()
            }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNotifIntent(intent)
    }

    private fun handleNotifIntent(intent: android.content.Intent?) {
        com.kreativekoala.cleanup.notify.MonthlyCleanup.consumeLaunch(intent)?.let { pendingPhotosTab.value = it }
        // Debug builds only (phone tests): `adb shell am start -n <pkg>/com.kreativekoala.cleanup.MainActivity --ez debug_cleanup_notice true`
        // runs one reminder check in ~15 s with the weekend/30-day gaps skipped and a 1-item threshold over the last 90 days.
        if (BuildConfig.DEBUG && intent?.getBooleanExtra("debug_cleanup_notice", false) == true) {
            intent.removeExtra("debug_cleanup_notice")
            com.kreativekoala.cleanup.notify.MonthlyCleanup.runDebugCheck(this)
        }
    }

    override fun onResume() {
        super.onResume()
        com.kreativekoala.cleanup.feedback.ExitFeedback.onVisible(this, true)
    }

    override fun onPause() {
        com.kreativekoala.cleanup.feedback.ExitFeedback.onVisible(this, false)
        super.onPause()
    }
}

@Composable
private fun CleanupApp(pendingPhotosTab: Int? = null, onPhotosTabOpened: () -> Unit = {}) {
    val navController = rememberNavController()

    // Check onboarding status from preferences
    val prefs = androidx.compose.ui.platform.LocalContext.current
        .getSharedPreferences("cleanup_prefs", android.content.Context.MODE_PRIVATE)
    var hasCompletedOnboarding by rememberSaveable {
        mutableStateOf(prefs.getBoolean("has_completed_onboarding", false))
    }

    val startDestination = if (hasCompletedOnboarding) Screen.Home.route else Screen.Onboarding.route

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val bottomNavRoutes = BottomNavItem.entries.map { it.screen.route }
    val showBottomBar = currentRoute in bottomNavRoutes

    // A tap on the monthly cleanup notice: open the Photos cleanup on the tab with most to review (after onboarding only).
    LaunchedEffect(pendingPhotosTab, navBackStackEntry != null) {
        if (pendingPhotosTab != null && navBackStackEntry != null && hasCompletedOnboarding) {
            navController.navigate("photos?tab=$pendingPhotosTab") { launchSingleTop = true }
            onPhotosTabOpened()
        }
    }

    // "Update available / What's new" card: Home only, never onboarding, paywall or a cleanup in progress.
    val whatsNewActivity = LocalContext.current as? Activity
    val onHome = currentRoute == Screen.Home.route
    LaunchedEffect(onHome) {
        if (onHome && whatsNewActivity != null) {
            delay(1_500)
            com.kreativekoala.whatsnew.WhatsNew.maybeShow(whatsNewActivity)
            // Then "Enjoying SmartSpace?" (stays away if WhatsNew or the review ask showed this session).
            EnjoyPrompt.maybeShow(whatsNewActivity, EnjoyPrompt.PLACEMENT_HOME)
        }
    }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                CleanupBottomNavBar(
                    currentRoute = currentRoute,
                    onNavigate = { screen ->
                        navController.navigate(screen.route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }
        }
    ) { innerPadding ->
        CleanupNavGraph(
            navController = navController,
            startDestination = startDestination,
            onOnboardingComplete = {
                hasCompletedOnboarding = true
                prefs.edit().putBoolean("has_completed_onboarding", true).apply()
                navController.navigate(Screen.Home.route) {
                    popUpTo(Screen.Onboarding.route) { inclusive = true }
                }
            },
            modifier = Modifier.padding(innerPadding)
        )
    }
}

/**
 * A finished cleanup is the app's success moment. It is counted about 1.5 s after the result shows, while the app is in
 * front. This sits at app level so that leaving the cleanup screen straight away does not lose it.
 */
@Composable
private fun AskForReviewAfterCleanup() {
    val activity = LocalContext.current as? Activity
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val pending by CleanupMoments.pending.collectAsState()
    LaunchedEffect(pending, lifecycle) {
        if (!pending) return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            delay(1_500)
            if (CleanupMoments.consume()) {
                // Monthly cleanup reminder: "since your last cleanup" starts now, and the one-time offer can show on Home.
                activity?.let { com.kreativekoala.cleanup.notify.MonthlyCleanup.onCleanupFinished(it) }
                RatingKit.trackAction(activity)
                // Same success for "Enjoying SmartSpace?"; offered on the result right after the review ask had its turn.
                EnjoyPrompt.recordSuccess(activity)
                EnjoyPrompt.maybeShow(activity, EnjoyPrompt.PLACEMENT_AFTER_CLEANUP)
            }
        }
    }
    // A purchase: RatingKit counts it as enough moments (its day gate and gaps still apply), 1.5 s after the paywall closed.
    val purchasePending by CleanupMoments.purchasePending.collectAsState()
    LaunchedEffect(purchasePending, lifecycle) {
        if (!purchasePending) return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            delay(1_500)
            if (CleanupMoments.consumePurchase()) RatingKit.trackPurchase(activity)
        }
    }
}

@Composable
private fun CleanupBottomNavBar(
    currentRoute: String?,
    onNavigate: (Screen) -> Unit
) {
    NavigationBar {
        BottomNavItem.entries.forEach { item ->
            val label = stringResource(item.labelRes)
            NavigationBarItem(
                icon = { Icon(item.icon, contentDescription = label) },
                label = { Text(label) },
                selected = currentRoute == item.screen.route,
                onClick = { onNavigate(item.screen) }
            )
        }
    }
}
