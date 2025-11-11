plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.luuvanchieu.m_hike_native"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.luuvanchieu.m_hike_native"
        minSdk = 29
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        val mapsApiKey: String? = project.findProperty("MAPS_API_KEY") as String?
        if (mapsApiKey != null) {
            resValue("string", "google_maps_key", mapsApiKey)
        }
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
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    // Enable ViewBinding
    buildFeatures {
        viewBinding = true
    }
}

dependencies {
    // AndroidX Core Libraries
    implementation(libs.appcompat)
    implementation(libs.material)
    implementation(libs.activity)
    implementation(libs.constraintlayout)
    implementation(libs.exifinterface)
    implementation(libs.core.splashscreen)

    // Google Play Services
    implementation(libs.play.services.maps)
    implementation(libs.play.services.location)
    implementation(libs.places)

    // Network & JSON Parsing
    implementation(libs.gson)
    implementation(libs.okhttp)

    // Testing Libraries
    testImplementation(libs.junit)
    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.espresso.core)

    // ViewModel và LiveData - Use version catalog
    implementation(libs.lifecycle.viewmodel)
    implementation(libs.lifecycle.livedata)
}