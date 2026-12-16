import de.undercouch.gradle.tasks.download.Download
import de.undercouch.gradle.tasks.download.Verify
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.roborazzi)
    alias(libs.plugins.aboutlibraries)
    alias(libs.plugins.download)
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

// Files too big for the repo, downloaded when the app builds.
val pinnedAssets = layout.buildDirectory.dir("generated/pinned-assets")
android.sourceSets.getByName("main").assets.directories.add(pinnedAssets.get().asFile.path)

/**
 * Downloads the file that the properties file [pinFile] pins by URL and SHA-256 into generated
 * assets at [assetPath], and checks its hash. Gradle skips the download while the pin is unchanged.
 */
fun downloadPinned(name: String, pinFile: String, assetPath: String): TaskProvider<Verify> {
    val pin = Properties().apply { file(pinFile).reader().use(::load) }
    val asset = pinnedAssets.get().file(assetPath).asFile
    val download = tasks.register<Download>("download$name") {
        src(pin.getProperty("url"))
        dest(asset)
        // Otherwise the plugin downloads on every build. It then keeps a file that's already
        // there, so when the pin changes the old file goes first.
        overwrite(false)
        doFirst { asset.delete() }
    }
    return tasks.register<Verify>("verify$name") {
        dependsOn(download)
        src(asset)
        algorithm("SHA-256")
        checksum(pin.getProperty("sha256"))
    }
}

val verifyPinnedAssets = listOf(
    downloadPinned("Map", "map.properties", "map/tel-aviv.pmtiles"),
    downloadPinned("StreetShapes", "street-shapes.properties", "streets/streets.geojson"),
)
tasks.named("preBuild") { dependsOn(verifyPinnedAssets) }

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

// The open-source licenses screen lists the libraries each build ships with, from their Maven
// metadata, so it stays right as dependencies change. Offline, so builds don't depend on the network.
// aboutlibraries/ adds what the metadata leaves out, such as the notices of the C++ libraries
// inside MapLibre's native engine.
aboutLibraries {
    offlineMode = true
    collect {
        configPath = layout.projectDirectory.dir("aboutlibraries")
    }
}

androidComponents {
    onVariants { variant ->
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
    implementation(libs.androidx.datastore)
    implementation(libs.androidx.work.runtime)
    implementation(libs.maplibre.android)
    implementation(libs.androidx.media3.exoplayer)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.work.testing)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
}
