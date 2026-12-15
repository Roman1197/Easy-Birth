import com.google.firebase.crashlytics.buildtools.gradle.CrashlyticsExtension
import java.util.Properties
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.googleServices)
    alias(libs.plugins.firebaseCrashlytics)
}

// Secrets stay out of version control: put them in local.properties (git-ignored)
// or pass them as Gradle properties / env vars on CI.
private val localSecrets = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) file.inputStream().use(::load)
}

private fun secret(name: String): String =
    localSecrets.getProperty(name)
        ?: providers.gradleProperty(name).orNull
        ?: providers.environmentVariable(name.uppercase().replace('.', '_')).orNull
        ?: ""

private val hasReleaseKey: Boolean = secret("release.keystore.path").isNotBlank()

android {
    namespace = "com.birthease.app"
    compileSdk = libs.versions.android.compileSdk.get().toInt()

    defaultConfig {
        applicationId = "com.birthease.app"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        // CI passes -PversionCode=<run number> and -PversionName=<tag>; local builds use 1 / 1.0.0.
        versionCode = providers.gradleProperty("versionCode").orNull?.toIntOrNull() ?: 1
        versionName = providers.gradleProperty("versionName").orNull ?: "1.0.0"

        buildConfigField("String", "REVENUECAT_API_KEY", "\"${secret("revenuecat.android.key")}\"")
        buildConfigField("String", "TERMS_URL", "\"${secret("legal.terms.url")}\"")
        buildConfigField("String", "PRIVACY_URL", "\"${secret("legal.privacy.url")}\"")
    }

    // Shared debug key (committed on purpose) so every CI build installs over the previous one.
    signingConfigs {
        // Upload key for Google Play. Provided by local.properties or CI secrets; never committed.
        create("release") {
            val path = secret("release.keystore.path")
            if (path.isNotBlank()) {
                storeFile = file(path)
                storePassword = secret("release.keystore.password")
                keyAlias = secret("release.key.alias")
                keyPassword = secret("release.key.password")
            }
        }
        getByName("debug") {
            storeFile = file("debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    buildFeatures {
        buildConfig = true
        compose = true
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("debug")
        }
        release {
            // Without the upload key, release builds are signed with the debug key so CI can still
            // verify the optimized (R8) build. Such APKs must never be uploaded to a store.
            signingConfig = if (hasReleaseKey) signingConfigs.getByName("release") else signingConfigs.getByName("debug")
            configure<CrashlyticsExtension> {
                // Upload R8 mapping files only for real (tagged, secret-backed) release builds.
                mappingFileUploadEnabled = hasReleaseKey
            }
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
}

kotlin {
    compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
}

dependencies {
    implementation(projects.composeApp)
    implementation(platform(libs.firebase.bom))
    implementation(libs.androidx.activity.compose)
    implementation(project.dependencies.platform(libs.koin.bom))
    implementation(libs.koin.android)
    debugImplementation(libs.compose.ui.tooling)
}
