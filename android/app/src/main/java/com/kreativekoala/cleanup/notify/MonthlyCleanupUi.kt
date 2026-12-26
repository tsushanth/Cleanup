package com.kreativekoala.cleanup.notify

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kreativekoala.cleanup.R

/** Home: offered once after the first finished cleanup. "Turn on" asks for the Android 13+ permission; "Not now" closes it for good. */
@Composable
fun MonthlyCleanupOfferCard(modifier: Modifier = Modifier) {
    val c = LocalContext.current
    val prefs = remember { MonthlyCleanupPrefs(c) }
    var visible by remember { mutableStateOf(MonthlyCleanupRules.shouldOffer(prefs.cleanupDone, prefs.offerDone, prefs.enabled)) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        NotifEvents.permission(granted, "home_offer")
        if (granted) MonthlyCleanup.setEnabled(c, true) else prefs.offerDone = true
        visible = false
    }
    if (!visible) return
    Card(modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.notif_cleanup_offer_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(
                stringResource(R.string.notif_cleanup_offer_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Button(onClick = {
                    if (MonthlyCleanup.needsRuntimePermission(c)) launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    else { MonthlyCleanup.setEnabled(c, true); visible = false }
                }) { Text(stringResource(R.string.notif_offer_turn_on)) }
                TextButton(onClick = { prefs.offerDone = true; visible = false }) { Text(stringResource(R.string.notif_offer_not_now)) }
            }
        }
    }
}

/** Settings row: Monthly cleanup reminder on/off. Turning it on asks for the permission when needed. */
@Composable
fun MonthlyCleanupSwitchRow() {
    val c = LocalContext.current
    var on by remember { mutableStateOf(MonthlyCleanupPrefs(c).enabled) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        NotifEvents.permission(granted, "settings")
        if (granted) { MonthlyCleanup.setEnabled(c, true); on = true }
    }
    ListItem(
        headlineContent = { Text(stringResource(R.string.notif_cleanup_setting)) },
        leadingContent = { Icon(Icons.Default.Notifications, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        trailingContent = { Switch(checked = on, onCheckedChange = null) },
        modifier = Modifier.toggleable(value = on, role = Role.Switch) { v ->
            if (v && MonthlyCleanup.needsRuntimePermission(c)) launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
            else { MonthlyCleanup.setEnabled(c, v); on = v }
        },
    )
}
