package com.derechagav.about

import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

/** Has Android say the app is this version, so tests stay the same from one version to the next. */
fun pretendVersion(name: String, build: Long) {
    val app = RuntimeEnvironment.getApplication()
    val info = app.packageManager.getPackageInfo(app.packageName, 0).apply {
        versionName = name
        longVersionCode = build
    }
    shadowOf(app.packageManager).installPackage(info)
}
