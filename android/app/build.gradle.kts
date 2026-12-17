import java.io.File

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

val releaseKeystorePath: String? =
    (project.findProperty("OWNLY_KEYSTORE_PATH") as String?) ?: System.getenv("OWNLY_KEYSTORE_PATH")
val releaseKeystorePassword: String? =
    (project.findProperty("OWNLY_KEYSTORE_PASSWORD") as String?) ?: System.getenv("OWNLY_KEYSTORE_PASSWORD")
val releaseKeyAlias: String? =
    (project.findProperty("OWNLY_KEY_ALIAS") as String?) ?: System.getenv("OWNLY_KEY_ALIAS")
val releaseKeyPassword: String? =
    (project.findProperty("OWNLY_KEY_PASSWORD") as String?) ?: System.getenv("OWNLY_KEY_PASSWORD")

val apiBaseUrlProp: String? =
    (project.findProperty("OWNLY_API_BASE_URL") as String?) ?: System.getenv("OWNLY_API_BASE_URL")

android {
    namespace = "com.ownly.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.ownly.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (!releaseKeystorePath.isNullOrBlank()
            && !releaseKeystorePassword.isNullOrBlank()
            && !releaseKeyAlias.isNullOrBlank()
            && !releaseKeyPassword.isNullOrBlank()
            && File(releaseKeystorePath).exists()
        ) {
            create("release") {
                storeFile = File(releaseKeystorePath)
                storePassword = releaseKeystorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        debug {
            val debugUrl = apiBaseUrlProp?.takeIf { it.isNotBlank() } ?: "http://10.0.2.2:8080/api/v1/"
            buildConfigField("String", "DEFAULT_BASE_URL", "\"$debugUrl\"")
            buildConfigField("boolean", "ALLOW_HTTP_SERVER_OVERRIDE", "true")
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            val prodUrl = apiBaseUrlProp?.takeIf { it.isNotBlank() } ?: "https://ownly-api.onrender.com/api/v1/"
            buildConfigField("String", "DEFAULT_BASE_URL", "\"$prodUrl\"")
            buildConfigField("boolean", "ALLOW_HTTP_SERVER_OVERRIDE", "false")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfigs.findByName("release")?.let {
                signingConfig = it
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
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
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material3.window)
    implementation(libs.androidx.compose.material.icons)
    implementation(libs.androidx.navigation.compose)

    implementation(libs.retrofit.core)
    implementation(libs.retrofit.gson)
    implementation(libs.okhttp.core)
    implementation(libs.okhttp.logging)
    implementation(libs.gson)

    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)

    implementation(libs.datastore.preferences)
    implementation(libs.work.runtime.ktx)
    implementation(libs.coroutines.android)
    implementation(libs.coil.compose)

    testImplementation(libs.junit)
    testImplementation(libs.coroutines.test)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
