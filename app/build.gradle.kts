plugins { id("com.android.application"); id("org.jetbrains.kotlin.android"); id("org.jetbrains.kotlin.kapt") }
android { namespace = "com.example.bugtracker"; compileSdk = 34
 defaultConfig { applicationId = "com.example.bugtracker"; minSdk = 23; targetSdk = 34; versionCode = 1; versionName = "1.0" }
 compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }; kotlinOptions { jvmTarget = "17" }
}
dependencies {
 implementation("androidx.activity:activity-ktx:1.9.2")
 implementation("androidx.lifecycle:lifecycle-viewmodel-savedstate:2.8.6")
 implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.6")
 implementation("androidx.room:room-runtime:2.6.1"); implementation("androidx.room:room-ktx:2.6.1"); kapt("androidx.room:room-compiler:2.6.1")
 implementation("androidx.work:work-runtime-ktx:2.9.1")
 implementation("com.squareup.retrofit2:retrofit:2.11.0"); implementation("com.squareup.retrofit2:converter-gson:2.11.0")
}

kapt {
    correctErrorTypes = true
}

android {
    buildFeatures {
        buildConfig = true
    }
    defaultConfig {
        buildConfigField(
            "String", "API_KEY",
            "\"" + (System.getenv("BUGTRACKER_API_KEY") ?: "") + "\""
        )
        buildConfigField(
            "String", "API_URL",
            "\"" + (System.getenv("BUGTRACKER_URL") ?: "http://10.0.2.2:8080/") + "\""
        )
    }
}
