plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

import java.util.Properties

/** Cloud Run DEV — web `HOSTED_API` / agent fallback. */
val hostedDevApi = "https://convene-api-u4i6xemyda-uc.a.run.app/api/v1/"

/** Cloud Run PROD — web `convene-api-prod` in agent/origin.mjs. */
val hostedProdApi = "https://convene-api-prod-296465730011.us-central1.run.app/api/v1/"

val keystorePropertiesFile = rootProject.file("keystore.properties")
val keystoreProperties = Properties().apply {
    if (keystorePropertiesFile.exists()) {
        keystorePropertiesFile.inputStream().use { load(it) }
    }
}

android {
    namespace = "com.ashapps.convene"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.ashapps.convene"
        minSdk = 33
        targetSdk = 37
        versionCode = 5
        versionName = "1.0.4"

        testInstrumentationRunner = "com.ashapps.convene.HiltTestRunner"

        // Live API by default. Instrumented tests override via TestApiFlagsModule.
        buildConfigField("boolean", "USE_MOCK_API", "false")
        // local* emulator → host. hostedDebug / release override below.
        buildConfigField(
            "String",
            "API_BASE_URL",
            "\"http://10.0.2.2:8080/api/v1/\"",
        )
        buildConfigField("boolean", "REWRITE_PRESIGNED_LOOPBACK", "true")
    }

    flavorDimensions += "backend"
    productFlavors {
        create("local") {
            dimension = "backend"
            // Inherits local URL from defaultConfig.
        }
        create("hosted") {
            dimension = "backend"
            isDefault = true
            // hostedDebug → Cloud Run DEV (same origin as web vite HOSTED_API).
            buildConfigField("String", "API_BASE_URL", "\"$hostedDevApi\"")
            buildConfigField("boolean", "REWRITE_PRESIGNED_LOOPBACK", "false")
        }
    }

    signingConfigs {
        create("release") {
            val storePath = keystoreProperties.getProperty("storeFile")
            if (!storePath.isNullOrBlank()) {
                storeFile = file(storePath)
                storePassword = keystoreProperties.getProperty("storePassword")
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            // Play / release → Cloud Run PROD (overrides hosted DEV).
            buildConfigField("String", "API_BASE_URL", "\"$hostedProdApi\"")
            buildConfigField("boolean", "REWRITE_PRESIGNED_LOOPBACK", "false")
            optimization {
                enable = true
            }
            // Package native .so symbol tables into the AAB for Play crash/ANR symbolication.
            ndk {
                debugSymbolLevel = "SYMBOL_TABLE"
            }
            signingConfig = if (keystorePropertiesFile.exists()) {
                signingConfigs.getByName("release")
            } else {
                signingConfigs.getByName("debug")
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
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material3.adaptive.navigation.suite)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)
    implementation(libs.hilt.android)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.okhttp)
    implementation(libs.okhttp.logging)
    implementation(libs.retrofit)
    implementation(libs.retrofit.kotlinx.serialization)
    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)
    ksp(libs.hilt.compiler)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.turbine)
    testImplementation(libs.okhttp.mockwebserver)

    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.hilt.android.testing)
    androidTestImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(libs.okhttp.mockwebserver)
    kspAndroidTest(libs.hilt.compiler)

    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
