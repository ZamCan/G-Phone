plugins { id("com.android.application") }

android {
    namespace = "tz.zamcan.gphone"
    compileSdk = 35
    defaultConfig {
        applicationId = "tz.zamcan.gphone"
        minSdk = 26
        targetSdk = 35
        versionCode = 8
        versionName = "1.7"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
