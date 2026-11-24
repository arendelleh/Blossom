plugins { id("com.android.application") }
android {
    namespace = "com.example.blossom"
    compileSdk { version = release(37) }
    defaultConfig {
        applicationId = "com.example.blossom"
        minSdk = 26
        targetSdk = 37
        versionCode = 3
        versionName = "1.1"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}
dependencies {
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test:runner:1.7.0")
    androidTestImplementation("androidx.test.ext:junit:1.3.0")
}
