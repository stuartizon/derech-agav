import java.net.URI
import java.security.MessageDigest
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.roborazzi)
}

android {
    namespace = "com.derechagav"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        applicationId = "com.derechagav"
        minSdk = 29
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
    }

    // A shared debug key, so each CI build installs over the last one.
    // It signs debug builds only and isn't a secret.
    signingConfigs {
        getByName("debug") {
            storeFile = file("debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    sourceSets {
        // The map style lives in map-style/ at the root of the repo.
        getByName("main").assets.directories.add("../map-style")
    }

    androidResources {
        // MapLibre reads the map file in small pieces, which needs it stored uncompressed.
        noCompress += listOf("pmtiles")
    }

    buildFeatures {
        compose = true
    }

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
        }
    }
}

kotlin {
    jvmToolchain(17)
}

// Screenshots of the screens are committed beside the tests, and the tests check them.
roborazzi {
    outputDir.set(file("src/test/screenshots"))
}

/**
 * Downloads a file that a properties file pins by URL and SHA-256, and checks the hash, into
 * generated assets at [assetPath]. Gradle skips it while the pin is unchanged.
 */
abstract class DownloadPinnedFile : DefaultTask() {
    @get:Input
    abstract val url: Property<String>

    @get:Input
    abstract val sha256: Property<String>

    @get:Input
    abstract val assetPath: Property<String>

    @get:Input
    abstract val pinFile: Property<String>

    @get:OutputDirectory
    abstract val assetsDir: DirectoryProperty

    @TaskAction
    fun download() {
        PinnedDownload.download(url.get(), sha256.get(), assetsDir.file(assetPath).get().asFile, pinFile.get())
    }
}

/**
 * Downloads [url] to [file], checking that it has the SHA-256 [sha256] that [pinFile] gives.
 * It downloads to a .part file first, so a failed download never leaves a file behind. It's in
 * an object, not a plain function, so the tasks that call it aren't tied to this script.
 */
object PinnedDownload {
    fun download(url: String, sha256: String, file: File, pinFile: String) {
        file.parentFile.mkdirs()
        val part = File(file.path + ".part")
        URI(url).toURL().openStream().use { input ->
            part.outputStream().use { input.copyTo(it) }
        }
        val digest = MessageDigest.getInstance("SHA-256")
        part.inputStream().use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                digest.update(buffer, 0, read)
            }
        }
        val actual = digest.digest().joinToString("") { "%02x".format(it) }
        if (actual != sha256) {
            part.delete()
            throw GradleException("$url has SHA-256 $actual, but $pinFile expects $sha256")
        }
        file.delete()
        check(part.renameTo(file)) { "Couldn't move $part to $file" }
    }
}

/**
 * Downloads the stories' recordings that pipeline/processed/recordings.json lists, checking each
 * one's SHA-256, into generated assets at recordings/<sha256>.mp3, where the app plays them.
 * They're in the app, rather than streamed as each story starts, so that playing a story tells no
 * server which street you're on.
 */
abstract class DownloadRecordings : DefaultTask() {
    @get:InputFile
    abstract val recordings: RegularFileProperty

    @get:OutputDirectory
    abstract val assetsDir: DirectoryProperty

    @TaskAction
    fun download() {
        val listed = groovy.json.JsonSlurper().parse(recordings.get().asFile) as Map<*, *>
        for (recording in (listed["recordings"] as Map<*, *>).values) {
            recording as Map<*, *>
            val sha256 = recording["sha256"] as String
            val file = assetsDir.file("recordings/$sha256.mp3").get().asFile
            if (!file.exists()) {
                PinnedDownload.download(recording["url"] as String, sha256, file, "pipeline/processed/recordings.json")
            }
        }
    }
}

val downloadRecordings = tasks.register<DownloadRecordings>("downloadRecordings") {
    recordings = file("../pipeline/processed/recordings.json")
    assetsDir = layout.buildDirectory.dir("generated/recordings-assets")
}

fun pin(fileName: String) = Properties().apply { file(fileName).reader().use(::load) }

/** The map file that app/map.properties pins, at map/tel-aviv.pmtiles. */
val downloadMap = tasks.register<DownloadPinnedFile>("downloadMap") {
    val pin = pin("map.properties")
    url = pin.getProperty("url")
    sha256 = pin.getProperty("sha256")
    assetPath = "map/tel-aviv.pmtiles"
    pinFile = "app/map.properties"
    assetsDir = layout.buildDirectory.dir("generated/map-assets")
}

/** The street shapes that app/street-shapes.properties pins, at streets/streets.geojson. */
val downloadStreetShapes = tasks.register<DownloadPinnedFile>("downloadStreetShapes") {
    val pin = pin("street-shapes.properties")
    url = pin.getProperty("url")
    sha256 = pin.getProperty("sha256")
    assetPath = "streets/streets.geojson"
    pinFile = "app/street-shapes.properties"
    assetsDir = layout.buildDirectory.dir("generated/street-shapes-assets")
}

/**
 * Copies the app's Rubik Medium into assets at fonts/Rubik-Medium.ttf, where the map style's
 * font-faces reads it for labels, so the font lives in the repo only once, in res/font.
 */
abstract class CopyMapFont : DefaultTask() {
    @get:InputFile
    abstract val font: RegularFileProperty

    @get:OutputDirectory
    abstract val assetsDir: DirectoryProperty

    @TaskAction
    fun copy() {
        font.get().asFile.copyTo(assetsDir.file("fonts/Rubik-Medium.ttf").get().asFile, overwrite = true)
    }
}

val copyMapFont = tasks.register<CopyMapFont>("copyMapFont") {
    font = layout.projectDirectory.file("src/main/res/font/rubik_medium.ttf")
    assetsDir = layout.buildDirectory.dir("generated/map-font-assets")
}

/**
 * Copies the stories from pipeline/processed into assets at stories/: the street guide's entries
 * in English, and the list of their recordings. The street shapes say which entry tells each
 * street's story.
 */
abstract class CopyStories : DefaultTask() {
    @get:InputFiles
    abstract val sources: ConfigurableFileCollection

    @get:OutputDirectory
    abstract val assetsDir: DirectoryProperty

    @TaskAction
    fun copy() {
        for (source in sources) {
            source.copyTo(assetsDir.file("stories/${source.name}").get().asFile, overwrite = true)
        }
    }
}

val copyStories = tasks.register<CopyStories>("copyStories") {
    sources.from(file("../pipeline/processed/street-guide.en.json"), file("../pipeline/processed/recordings.json"))
    assetsDir = layout.buildDirectory.dir("generated/stories-assets")
}

androidComponents {
    onVariants { variant ->
        variant.sources.assets?.addGeneratedSourceDirectory(downloadMap, DownloadPinnedFile::assetsDir)
        variant.sources.assets?.addGeneratedSourceDirectory(downloadStreetShapes, DownloadPinnedFile::assetsDir)
        variant.sources.assets?.addGeneratedSourceDirectory(copyMapFont, CopyMapFont::assetsDir)
        variant.sources.assets?.addGeneratedSourceDirectory(copyStories, CopyStories::assetsDir)
        variant.sources.assets?.addGeneratedSourceDirectory(downloadRecordings, DownloadRecordings::assetsDir)
    }
}

tasks.withType<Test>().configureEach {
    testLogging {
        events("failed")
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.datastore)
    implementation(libs.maplibre.android)
    implementation(libs.androidx.media3.exoplayer)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
}
