// فایل: app/build.gradle.kts (نسخه نهایی و اصلاح شده)

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    // نیازی به پلاگین Compose نیست
}

android {
    namespace = "com.example.spycam" // اصلاح شد
    compileSdk = 36

    defaultConfig {
        applicationId = "com.example.spycam" // اصلاح شد
        minSdk = 24
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }

    kotlinOptions {
        jvmTarget = "1.8"
    }

    // این بخش برای غیرفعال کردن Compose است
    buildFeatures {
        viewBinding = true // فعال کردن ViewBinding برای دسترسی آسان‌تر به View ها
        compose = false
    }
}

dependencies {
    // ✅ وابستگی‌های ضروری برای سیستم View (XML)
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("com.google.android.material:material:1.12.0")

    // وابستگی‌های اصلی که از قبل داشتیم و درست هستند
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)

    // CameraX (این‌ها درست هستند و باقی می‌مانند)
    implementation(libs.androidx.camera.core)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.video)
    implementation(libs.androidx.camera.view)

    // Lifecycle Service
    implementation(libs.androidx.lifecycle.service)

    // Coroutine
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3")

    // Testing
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
}
