package com.derechagav

import androidx.datastore.dataStoreFile
import com.derechagav.stories.recordingsDir
import com.derechagav.stories.storiesFile
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.xmlpull.v1.XmlPullParser
import java.io.File

/**
 * Checks what Android copies to its backup, and to a new phone. It takes 25 MB at most for each
 * app, and nothing at all from one with more, so the stories have to stay out.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BackupTest {

    private val app = RuntimeEnvironment.getApplication()

    @Test
    fun `progress and settings are backed up`() {
        listOf("walked-streets.json", "past-walks.json", "settings.json").map(app::dataStoreFile).forEach { file ->
            backups().forEach { (backup, included) -> assertTrue("$file isn't in the $backup", included.any(file::startsWith)) }
        }
    }

    @Test
    fun `the stories, which download again, aren't backed up`() {
        listOf(storiesFile(app), recordingsDir(app)).forEach { file ->
            backups().forEach { (backup, included) ->
                assertFalse("$file is in the $backup", included.isEmpty() || included.any(file::startsWith))
            }
        }
    }

    /** The files and folders each kind of backup includes. With none listed, it includes them all. */
    private fun backups(): Map<String, List<File>> {
        val rules = rules("dataExtractionRules")
        return mapOf(
            "cloud backup" to included(rules, "cloud-backup"),
            "move to a new phone" to included(rules, "device-transfer"),
            "backup on Android 11 and earlier" to included(rules("fullBackupContent"), "full-backup-content"),
        )
    }

    /** The rules file this attribute of the app's manifest points to, or 0 if it has none. */
    private fun rules(attribute: String): Int = app.assets.openXmlResourceParser("AndroidManifest.xml").use { xml ->
        while (xml.name != "application") check(xml.next() != XmlPullParser.END_DOCUMENT)
        xml.getAttributeResourceValue("http://schemas.android.com/apk/res/android", attribute, 0)
    }

    private fun included(rules: Int, section: String): List<File> {
        if (rules == 0) return emptyList()
        val included = mutableListOf<File>()
        var inSection = false
        app.resources.getXml(rules).use { xml ->
            while (xml.next() != XmlPullParser.END_DOCUMENT) {
                if (xml.name == section) inSection = xml.eventType == XmlPullParser.START_TAG
                if (inSection && xml.eventType == XmlPullParser.START_TAG && xml.name == "include") {
                    check(xml.getAttributeValue(null, "domain") == "file") { "This test only knows the app's own files" }
                    included += File(app.filesDir, xml.getAttributeValue(null, "path"))
                }
            }
        }
        return included
    }
}
