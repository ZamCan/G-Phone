plugins { id("com.android.application") }

android {
    namespace = "com.zamcan.gphone"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.zamcan.gphone"
        minSdk = 26
        targetSdk = 35
        versionCode = 5
        versionName = "1.4"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
