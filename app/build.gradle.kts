import java.net.URI
import java.security.MessageDigest
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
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

/**
 * Downloads the map file that app/map.properties pins, and checks its SHA-256, into
 * generated assets at map/tel-aviv.pmtiles. Gradle skips it while the pin is unchanged.
 */
abstract class DownloadMap : DefaultTask() {
    @get:Input
    abstract val url: Property<String>

    @get:Input
    abstract val sha256: Property<String>

    @get:OutputDirectory
    abstract val assetsDir: DirectoryProperty

    @TaskAction
    fun download() {
        val file = assetsDir.file("map/tel-aviv.pmtiles").get().asFile
        file.parentFile.mkdirs()
        val part = File(file.path + ".part")
        URI(url.get()).toURL().openStream().use { input ->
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
        if (actual != sha256.get()) {
            part.delete()
            throw GradleException("${url.get()} has SHA-256 $actual, but app/map.properties expects ${sha256.get()}")
        }
        file.delete()
        check(part.renameTo(file)) { "Couldn't move the map into $file" }
    }
}

val mapPin = Properties().apply { file("map.properties").reader().use(::load) }

val downloadMap = tasks.register<DownloadMap>("downloadMap") {
    url = mapPin.getProperty("url")
    sha256 = mapPin.getProperty("sha256")
    assetsDir = layout.buildDirectory.dir("generated/map-assets")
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

androidComponents {
    onVariants { variant ->
        variant.sources.assets?.addGeneratedSourceDirectory(downloadMap, DownloadMap::assetsDir)
        variant.sources.assets?.addGeneratedSourceDirectory(copyMapFont, CopyMapFont::assetsDir)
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
    implementation(libs.maplibre.android)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
}
