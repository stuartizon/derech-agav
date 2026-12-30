package com.derechagav.stories

import android.content.Context
import androidx.core.content.edit

private const val CHECKED_AT_UPDATE = "checked_at_update"

/**
 * Deletes the stories files on the phone that the app can't read, the first time it opens after
 * the app itself was installed or updated. The files outlive an update, and a newer app may not
 * read what an older one downloaded. It checks only then, as reading them takes a moment.
 */
fun checkStoriesAfterAppUpdate(context: Context) {
    val updatedAt = context.packageManager.getPackageInfo(context.packageName, 0).lastUpdateTime
    val checks = context.getSharedPreferences("stories", Context.MODE_PRIVATE)
    if (checks.getLong(CHECKED_AT_UPDATE, -1) == updatedAt) return
    storyDownload(context).deleteUnreadable()
    checks.edit { putLong(CHECKED_AT_UPDATE, updatedAt) }
}
