package com.derechagav

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

class MainActivity : ComponentActivity() {

    /** Whether to open About, as asked by the intent that opened the app, until it's open. */
    private var openAbout by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Only for a fresh start: once About has opened, the screens remember it themselves.
        if (savedInstanceState == null) openAbout = opensAbout(intent)
        enableEdgeToEdge()
        setContent { AppScreens(openAbout = openAbout, onAboutOpened = { openAbout = false }) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (opensAbout(intent)) openAbout = true
    }

    /** Android calls this for every touch, so a walk doesn't end by itself while you're using the app. */
    override fun onUserInteraction() {
        super.onUserInteraction()
        (application as DerechAgavApplication).walk.onUserInteraction()
    }
}

/**
 * Opens the app at About, over My Tel Aviv and the map, such as from the notification while the
 * stories update, since About says how the update is getting on. If the app is open already, it
 * stays as it is underneath, walk and all.
 */
fun openAboutIntent(context: Context): PendingIntent {
    val openAbout = Intent(context, MainActivity::class.java)
        .setAction(ACTION_OPEN_ABOUT)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
    return PendingIntent.getActivity(context, 0, openAbout, PendingIntent.FLAG_IMMUTABLE)
}

/** Whether the [intent] asks to open the app at About. */
fun opensAbout(intent: Intent?): Boolean = intent?.action == ACTION_OPEN_ABOUT

private const val ACTION_OPEN_ABOUT = "com.derechagav.OPEN_ABOUT"
