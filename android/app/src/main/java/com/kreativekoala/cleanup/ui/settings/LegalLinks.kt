package com.kreativekoala.cleanup.ui.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log

/** The published pages: the Play listing links the privacy policy, and the iOS app links both. */
object LegalLinks {
    const val PRIVACY = "https://kreativekoala.llc/privacy"
    const val TERMS = "https://kreativekoala.llc/terms"

    fun open(context: Context, url: String) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        // A device without a browser must not crash the settings screen.
        runCatching { context.startActivity(intent) }.onFailure { Log.w("LegalLinks", "No app can open $url", it) }
    }
}
