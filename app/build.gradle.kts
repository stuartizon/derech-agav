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

    buildFeatures {
        compose = true
    }

    // The map file, downloaded by ./go download-map rather than committed (ADR 0004).
    sourceSets {
        getByName("main").assets.directories.add("downloads")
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
 * Checks that the map file `./go download-map` puts in downloads/ is the one app/map.properties
 * pins. Gradle doesn't download it, so a build without it fails here rather than shipping no map.
 */
abstract class CheckMap : DefaultTask() {
    @get:Input
    abstract val sha256: Property<String>

    @get:Internal
    abstract val mapFile: RegularFileProperty

    @TaskAction
    fun check() {
        val file = mapFile.get().asFile
        if (!file.exists()) {
            throw GradleException("$file is missing. Run ./go download-map at the root of the repo.")
        }
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                digest.update(buffer, 0, read)
            }
        }
        val actual = digest.digest().joinToString("") { "%02x".format(it) }
        if (actual != sha256.get()) {
            throw GradleException("$file isn't the map app/map.properties pins. Run ./go download-map at the root of the repo.")
        }
    }
}

val checkMap = tasks.register<CheckMap>("checkMap") {
    sha256 = Properties().apply { file("map.properties").reader().use(::load) }.getProperty("sha256")
    mapFile = layout.projectDirectory.file("downloads/map/tel-aviv.pmtiles")
}

tasks.named("preBuild") { dependsOn(checkMap) }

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
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
}
