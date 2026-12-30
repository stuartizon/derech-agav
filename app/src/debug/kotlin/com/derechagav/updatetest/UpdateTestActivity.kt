package com.derechagav.updatetest

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import androidx.work.WorkManager
import androidx.work.await
import com.derechagav.MainActivity
import com.derechagav.stories.WorkStoryDownloads
import com.derechagav.stories.foregroundTestFile
import com.derechagav.stories.limits
import com.derechagav.stories.recordingsDir
import com.derechagav.stories.stopLogFile
import com.derechagav.stories.storiesFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** A test build's screen: sets the stories back, so there's an update, and says why downloads stopped. */
class UpdateTestActivity : ComponentActivity() {
    private var log by mutableStateOf("")
    private var limits by mutableStateOf("")
    private var message by mutableStateOf("")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(Modifier.fillMaxSize()) {
                    Column(
                        Modifier.safeDrawingPadding().padding(24.dp).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Text("Story update test", style = MaterialTheme.typography.headlineSmall)
                        Text("Takes 500 stories off this phone, then opens the app, which downloads them again as an update.")
                        Button(onClick = { setBack(foreground = false) }) { Text("Set the stories back") }
                        Button(onClick = { setBack(foreground = true) }) { Text("Set back, with a lasting notification") }
                        if (message.isNotEmpty()) Text(message)
                        Text("What Android says now", style = MaterialTheme.typography.titleMedium)
                        Text("Android ${android.os.Build.VERSION.SDK_INT}, $limits")
                        Text("Why downloads stopped", style = MaterialTheme.typography.titleMedium)
                        Text(log.ifEmpty { "Nothing yet" })
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        limits = limits(this)
        log = stopLogFile(this).takeIf { it.exists() }?.readLines()?.takeLast(40)?.reversed()?.joinToString("\n").orEmpty()
    }

    private fun setBack(foreground: Boolean) {
        if (!storiesFile(this).exists()) {
            message = "The first download has to finish first."
            return
        }
        message = "Setting them back…"
        lifecycleScope.launch {
            WorkManager.getInstance(this@UpdateTestActivity).cancelUniqueWork(WorkStoryDownloads.WORK_NAME).await()
            delay(1_000) // For a download that was running to end.
            withContext(Dispatchers.IO) {
                stopLogFile(this@UpdateTestActivity).delete()
                val flag = foregroundTestFile(this@UpdateTestActivity)
                if (foreground) flag.writeText("") else flag.delete()
                setStoriesBack(storiesFile(this@UpdateTestActivity), recordingsDir(this@UpdateTestActivity), 500)
            }
            message = ""
            startActivity(
                Intent(this@UpdateTestActivity, MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK),
            )
        }
    }
}
