import com.github.triplet.gradle.androidpublisher.ReleaseStatus
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.play.publisher)
}

val keystoreProps = Properties().apply {
    val f = rootProject.file("keystore.properties") // local only, git-ignored
    if (f.exists()) f.inputStream().use { load(it) }
}

fun signingValue(env: String, prop: String): String? =
    System.getenv(env)?.takeIf { it.isNotBlank() } ?: keystoreProps.getProperty(prop)?.takeIf { it.isNotBlank() }

android {
    namespace = "com.happypuppy.daycounter"
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "com.happypuppy.daycounter"
        minSdk = 31
        targetSdk = 36
        // CI passes -PversionCode=NNN / -PversionName=... (or VERSION_CODE / VERSION_NAME env).
        versionCode = (project.findProperty("versionCode") as String?)?.toInt()
            ?: System.getenv("VERSION_CODE")?.toInt()
            ?: 1
        versionName = (project.findProperty("versionName") as String?)
            ?: System.getenv("VERSION_NAME")
            ?: "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    val releaseKeystorePath = signingValue("ANDROID_KEYSTORE_PATH", "storeFile")
    signingConfigs {
        if (releaseKeystorePath != null) {
            create("release") {
                storeFile = file(releaseKeystorePath)
                storePassword = signingValue("ANDROID_KEYSTORE_PASSWORD", "storePassword")
                keyAlias = signingValue("ANDROID_KEY_ALIAS", "keyAlias")
                keyPassword = signingValue("ANDROID_KEY_PASSWORD", "keyPassword")
            }
        }
    }

    buildTypes {
        debug {
            // Adds the en-XA (accented, expanded) and ar-XB (mirrored) pseudolocales to debug builds only.
            isPseudoLocalesEnabled = true
        }
        release {
            // R8 full mode: code shrinking, optimization, and resource shrinking.
            // Keep rules for Room/Koin/Coroutines/Navigation live in proguard-rules.pro.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            if (releaseKeystorePath != null) {
                signingConfig = signingConfigs.getByName("release")
            }
            ndk {
                // Include native symbol tables for .so libs from dependencies (graphics.path, datastore).
                debugSymbolLevel = "SYMBOL_TABLE"
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
        // BuildConfig.DEBUG is referenced by Log.d guards across the app to
        // strip debug logging from release builds.
        buildConfig = true
    }

    lint {
        checkDependencies = true
    }

    sourceSets {
        getByName("androidTest").assets.directories.add("$projectDir/schemas")
    }

    testOptions {
        unitTests {
            // Return default values (0 / null / false) from Android framework
            // stubs instead of throwing `Method ... not mocked`. The ViewModel
            // calls `android.util.Log.d` from inside coroutines launched on
            // viewModelScope; the unmocked exception silently aborted the
            // coroutine before any state update could be observed.
            isReturnDefaultValues = true
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

// Run unit tests on JDK 21 (matches CI). BreakIterator only follows extended grapheme
// clusters from JDK 20, which IsSingleGraphemeTest relies on. Test JVM only: compile
// and bytecode targets stay at 17.
tasks.withType<Test>().configureEach {
    javaLauncher.set(
        javaToolchains.launcherFor {
            languageVersion.set(JavaLanguageVersion.of(21))
        }
    )
}

// Local / CI policy gate: Google Play requires targetSdk >= 36 for phone/tablet releases (2026 floor).
val minPlayTargetSdk = 36
androidComponents {
    onVariants(selector().withBuildType("release")) { variant ->
        val target = variant.targetSdk.apiLevel
        check(target >= minPlayTargetSdk) {
            "targetSdk $target < $minPlayTargetSdk required by Google Play"
        }
    }
}

play {
    // Keyless auth via Application Default Credentials (WIF credentials file in GitHub Actions).
    useApplicationDefaultCredentials.set(true)
    track.set("internal")
    releaseStatus.set(ReleaseStatus.COMPLETED)
    defaultToAppBundles.set(true)
}

dependencies {
    implementation(project(":shared"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material3.adaptive)

    implementation(libs.room.runtime)
    implementation(libs.androidx.room.ktx)

    implementation(project.dependencies.platform(libs.koin.bom))
    implementation(libs.koin.core)
    implementation(libs.koin.android)
    implementation(libs.koin.androidx.compose)
    implementation(libs.androidx.material.icons.extended)



    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.navigation.compose)
    // Required by Navigation Compose type-safe @Serializable routes (P2-7).
    implementation(libs.kotlinx.serialization.json)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.turbine)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.room.testing)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)
}

// Keep existing cicd/ scripts (`./gradlew testDebugUnitTest`) running :shared host tests too.
tasks.matching { it.name == "testDebugUnitTest" }.configureEach {
    dependsOn(":shared:testAndroidHostTest")
}