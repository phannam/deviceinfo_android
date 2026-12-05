plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

android {
    namespace = "vn.npstudio.deviceinfo"
    compileSdk {
        version = release(libs.versions.compileSdk.get().toInt()) {
            minorApiLevel = libs.versions.compileSdkMinor.get().toInt()
        }
    }

    defaultConfig {
        applicationId = "vn.npstudio.deviceinfo"
        minSdk = libs.versions.minSdk.get().toInt()
        targetSdk = libs.versions.targetSdk.get().toInt()
        versionCode = 1
        versionName = "1.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // true: Storage analysis walks the whole shared storage with MANAGE_EXTERNAL_STORAGE ("All files access").
        // false: falls back to MediaStore + user-picked SAF folders (Play-policy friendly, scans less).
        buildConfigField("boolean", "ALL_FILES_ACCESS", "true")
    }

    buildTypes {
        release {
            optimization {
                enable = true
            }
        }
    }

    buildFeatures {
        viewBinding = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.fragment.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(appLibs.androidx.recyclerview)
    implementation(appLibs.androidx.viewpager2)
    implementation(appLibs.androidx.annotation)
    implementation(appLibs.androidx.window)
    implementation(libs.material)
    implementation(appLibs.play.services.ads.identifier)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(appLibs.turbine)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(appLibs.androidx.test.runner)
}
