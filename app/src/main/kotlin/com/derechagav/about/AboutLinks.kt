package com.derechagav.about

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import com.derechagav.R

/** Where About's links go. */
object AboutLinks {
    const val MAP_COPYRIGHT = "https://www.openstreetmap.org/copyright"
    const val SOURCE_CODE = "https://github.com/stuartizon/derech-agav"
}

/** Opens [url] in the browser. */
fun Context.openWebPage(url: String) = startIfPossible(Intent(Intent.ACTION_VIEW, Uri.parse(url)))

/** Starts an email to the feedback address, in whichever email app the user has. */
fun Context.writeFeedback() = startIfPossible(
    Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${getString(R.string.about_feedback_address)}"))
        .putExtra(Intent.EXTRA_SUBJECT, getString(R.string.about_feedback_subject)),
)

/** Opens the app's page in Android's settings, where its permissions change. */
fun Context.openAppSettings() =
    startIfPossible(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)))

/** Starts [intent], or does nothing if the phone has no app for it, such as no email app. */
private fun Context.startIfPossible(intent: Intent) {
    try {
        startActivity(intent)
    } catch (_: ActivityNotFoundException) {
    }
}

/** The app's version and build, as "Version 0.1.0 (build 1)". */
fun Context.versionText(): String {
    val info = packageManager.getPackageInfo(packageName, 0)
    return getString(R.string.about_version, info.versionName, info.longVersionCode.toInt())
}
