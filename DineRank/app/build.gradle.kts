import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.kapt)
    alias(libs.plugins.hilt)
}

val localProps = Properties().apply {
    val f = rootProject.file("local.properties")
    if (f.exists()) load(f.inputStream())
}

android {
    namespace = "com.dinerank.app"
    compileSdk = 34

    defaultConfig {
        applicationId   = "com.dinerank.app"
        minSdk          = 26
        targetSdk       = 34
        versionCode     = 1
        versionName     = "1.0"

        buildConfigField("String", "NAVER_CLIENT_ID",     "\"${localProps["NAVER_CLIENT_ID"] ?: ""}\"")
        buildConfigField("String", "NAVER_CLIENT_SECRET", "\"${localProps["NAVER_CLIENT_SECRET"] ?: ""}\"")
        buildConfigField("String", "GOOGLE_API_KEY",      "\"${localProps["GOOGLE_API_KEY"] ?: ""}\"")
        buildConfigField("String", "KAKAO_REST_API_KEY",  "\"${localProps["KAKAO_REST_API_KEY"] ?: ""}\"")
    }

    buildFeatures {
        compose     = true
        buildConfig = true
    }
    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.14"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons.ext)
    implementation(libs.navigation.compose)
    implementation(libs.lifecycle.viewmodel.compose)
    implementation(libs.lifecycle.runtime.ktx)
    implementation(libs.retrofit.core)
    implementation(libs.retrofit.moshi)
    implementation(libs.okhttp.core)
    implementation(libs.okhttp.logging)
    implementation(libs.moshi.kotlin)
    kapt(libs.moshi.codegen)
    implementation(libs.coil.compose)
    implementation(libs.coroutines.android)
    implementation(libs.hilt.android)
    kapt(libs.hilt.compiler)
    implementation(libs.hilt.navigation.compose)
    implementation(libs.accompanist.webview)
    implementation(libs.play.services.location)
    implementation(libs.coroutines.play.services)
    debugImplementation(libs.compose.ui.tooling)
}
