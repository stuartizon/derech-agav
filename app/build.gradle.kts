import de.undercouch.gradle.tasks.download.Download
import groovy.json.JsonSlurper
import java.security.MessageDigest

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
        // The version people see, raised by hand for each release. The build number is below.
        versionName = "0.9"
        versionCode = 1
        manifestPlaceholders["label"] = "@string/app_name"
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
        // The upload key, which shows Google Play that a release comes from us. It's a secret, so
        // only the release workflow has it. Without it, a release builds unsigned.
        providers.environmentVariable("UPLOAD_KEYSTORE").orNull?.let { keystore ->
            create("upload") {
                storeFile = file(keystore)
                storePassword = providers.environmentVariable("UPLOAD_KEYSTORE_PASSWORD").get()
                keyAlias = "upload"
                keyPassword = storePassword
            }
        }
    }

    buildTypes {
        debug {
            // An app of its own, so it can be on a phone beside the one from Google Play. That one
            // is signed with another key, so neither could install over the other.
            applicationIdSuffix = ".debug"
            manifestPlaceholders["label"] = "Derech Agav Debug"

            // The commit, so a build on a phone can be traced to its code: "0.9-1f1bec0".
            providers.environmentVariable("COMMIT").orNull?.let { versionNameSuffix = "-${it.take(7)}" }
        }
        release {
            signingConfig = signingConfigs.findByName("upload")
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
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

// The map the app starts with: the tiles, street shapes and style that the manifest on R2 names
// when the app builds, so it shows Tel Aviv offline before it has downloaded anything.
val filesUrl = "https://files.derechagav.com"
val mapAssets = layout.buildDirectory.dir("generated/map-assets")
android.sourceSets.getByName("main").assets.directories.add(mapAssets.get().asFile.path)

val manifestFile = layout.buildDirectory.file("manifest/v5.json").get().asFile
val downloadManifest = tasks.register<Download>("downloadManifest") {
    src("$filesUrl/app/manifest/v5.json")
    dest(manifestFile)
    // The manifest changes, so every build fetches it again.
    outputs.upToDateWhen { false }
}

/** The SHA-256 of the map's [part] in the manifest, once it has downloaded. */
fun mapPart(part: String): Provider<String> = providers.provider {
    @Suppress("UNCHECKED_CAST")
    val map = (JsonSlurper().parse(manifestFile) as Map<String, Any>)["map"] as Map<String, Map<String, String>>?
        ?: throw GradleException("The manifest at $filesUrl names no map yet. Run the Pipeline workflow on main.")
    map.getValue(part).getValue("sha256")
}

fun sha256Of(file: File): String =
    MessageDigest.getInstance("SHA-256").digest(file.readBytes()).joinToString("") { "%02x".format(it) }

/**
 * Downloads the map's [part] that the manifest names, from [folder] on R2, into the map's assets at
 * [assetPath], and checks its hash. Gradle skips the download while the file there is the one the
 * manifest names.
 */
fun downloadMapPart(name: String, part: String, folder: String, extension: String, assetPath: String): TaskProvider<Download> {
    val sha256 = mapPart(part)
    val asset = mapAssets.get().file(assetPath).asFile
    return tasks.register<Download>("download$name") {
        dependsOn(downloadManifest)
        src(sha256.map { "$filesUrl/app/$folder/$it.$extension" })
        dest(asset)
        // Otherwise the plugin downloads on every build. It then keeps a file that's already
        // there, so when the manifest names another, the old file goes first.
        overwrite(false)
        doFirst { if (asset.exists() && sha256Of(asset) != sha256.get()) asset.delete() }
        // The plugin's Verify task needs the hash before the manifest has downloaded.
        doLast {
            val actual = sha256Of(asset)
            if (actual != sha256.get()) {
                asset.delete()
                throw GradleException("$asset has SHA-256 $actual, not ${sha256.get()} as the manifest says")
            }
        }
    }
}

val mapAssetDownloads = listOf(
    downloadMapPart("Map", "tiles", "map", "pmtiles", "map/tel-aviv.pmtiles"),
    downloadMapPart("StreetShapes", "street_shapes", "street-shapes", "geojson", "streets/streets.geojson"),
    downloadMapPart("MapStyle", "style", "style", "json", "style.json"),
)
tasks.named("preBuild") { dependsOn(mapAssetDownloads) }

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
    // Google Play needs a higher build number for each upload, so CI gives its run number. Debug
    // builds all stay at 1: Android refuses to install one over a build with a higher number,
    // which would stop you going back from a pull request's build to an older one.
    onVariants(selector().withBuildType("release")) { variant ->
        val buildNumber = providers.environmentVariable("BUILD_NUMBER").map(String::toInt).orElse(1)
        variant.outputs.forEach { it.versionCode.set(buildNumber) }
    }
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
    implementation(libs.coil.compose)
    implementation(libs.okhttp)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.work.testing)
    testImplementation(libs.okhttp.mockwebserver)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
}
