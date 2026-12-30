package com.derechagav.updatetest

import com.derechagav.stories.StoryFile
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** Takes the last [count] stories, and files only they use, off the phone, so the live ones are an update. */
fun setStoriesBack(storiesFile: File, dir: File, count: Int): Int {
    val json = JSONObject(storiesFile.readText())
    val stories = json.getJSONArray("stories")
    val kept = JSONArray()
    for (i in 0 until maxOf(1, stories.length() - count)) kept.put(stories.getJSONObject(i))
    json.put("stories", kept)
    val text = json.toString()
    val used = StoryFile.listFromJson(text).map { it.name }.toSet()
    val temporary = File(storiesFile.parentFile, "stories.test.json")
    temporary.writeText(text)
    File(storiesFile.parentFile, "${storiesFile.nameWithoutExtension}.newer.json").delete()
    check(temporary.renameTo(storiesFile))
    val gone = dir.listFiles().orEmpty().filter { it.name !in used }
    gone.forEach { it.delete() }
    return gone.size
}
