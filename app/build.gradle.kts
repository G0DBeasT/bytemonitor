import java.util.Properties
import java.io.FileInputStream

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

fun computeVersionCodeFromSemVer(versionName: String): Int {
    val parts = versionName.trim().removePrefix("v").removePrefix("V")
        .substringBefore('+').substringBefore('-').split('.')
    require(parts.size in 1..3) { "Invalid version name: $versionName" }
    val major = parts[0].toInt()
    val minor = parts.getOrNull(1)?.toInt() ?: 0
    val patch = parts.getOrNull(2)?.toInt() ?: 0
    require(major >= 0 && minor in 0..999 && patch in 0..999) {
        "Version components don't fit the version code: $versionName"
    }
    return Math.toIntExact(major * 1_000_000L + minor * 1_000L + patch).coerceAtLeast(1)
}

val appVersionName = providers.gradleProperty("appVersionName")
    .orElse(providers.environmentVariable("APP_VERSION_NAME"))
    .getOrElse("0.0.21").trim().removePrefix("v").removePrefix("V")
val appVersionCode = providers.gradleProperty("appVersionCode")
    .orElse(providers.environmentVariable("APP_VERSION_CODE"))
    .orNull?.toInt()?.coerceAtLeast(1) ?: computeVersionCodeFromSemVer(appVersionName)

base {
    archivesName.set("ByteMonitor-v$appVersionName")
}

android {
    namespace = "com.godbeast.datamonitor"
    compileSdk = 37

    defaultConfig {
        applicationId = "io.github.g0dbeast.bytemonitor"
        minSdk = 29
        targetSdk = 37
        versionCode = appVersionCode
        versionName = appVersionName
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // Required for F-Droid & IzzyOnDroid reproducible builds (strips Google's encrypted SigningBlock)
    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }

    signingConfigs {
        create("release") {
            val keystorePropertiesFile = rootProject.file("local.properties")
            val keystoreProperties = Properties()
            if (keystorePropertiesFile.exists()) {
                keystoreProperties.load(FileInputStream(keystorePropertiesFile))
            }

            val envStoreFile = System.getenv("RELEASE_STORE_FILE")
            val propStoreFile = keystoreProperties.getProperty("RELEASE_STORE_FILE")
            val resolvedStoreFile = envStoreFile?.takeIf { it.isNotBlank() } ?: propStoreFile

            if (!resolvedStoreFile.isNullOrBlank() && file(resolvedStoreFile).exists()) {
                storeFile = file(resolvedStoreFile)
                storePassword = System.getenv("RELEASE_STORE_PASSWORD")
                    ?: keystoreProperties.getProperty("RELEASE_STORE_PASSWORD") ?: ""
                keyAlias = System.getenv("RELEASE_KEY_ALIAS")
                    ?: keystoreProperties.getProperty("RELEASE_KEY_ALIAS") ?: ""
                keyPassword = System.getenv("RELEASE_KEY_PASSWORD")
                    ?: keystoreProperties.getProperty("RELEASE_KEY_PASSWORD") ?: ""
            }
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            val releaseSigning = signingConfigs.getByName("release")
            if (releaseSigning.storeFile != null) {
                signingConfig = releaseSigning
            } else {
                logger.warn("RELEASE_STORE_FILE not configured; producing unsigned release artifact.")
            }
            ndk {
                debugSymbolLevel = "FULL"
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }

    @Suppress("UnstableApiUsage")
    bundle {
        language {
            enableSplit = false
        }
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }

    lint {
        ignoreTestSources = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3.adaptive.layout)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.material)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.material.kolor.material3)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.androidx.core)
    testImplementation(libs.androidx.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.runner)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
tasks.register<Copy>("copyReleaseOutputs") {
    description = "Copies the release APK and AAB files to a single directory for easier access."
    dependsOn("bundleRelease", "assembleRelease")
    from(layout.buildDirectory.dir("outputs/bundle/release")) {
        include("*.aab")
    }
    from(layout.buildDirectory.dir("outputs/apk/release")) {
        include("*.apk")
    }
    into(layout.buildDirectory.dir("outputs/all-releases"))
}
