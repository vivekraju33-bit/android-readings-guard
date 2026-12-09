plugins { id("com.android.application") }

android {
    namespace = "com.cookieejar.readingsguard.sample"
    compileSdk = 36
    defaultConfig {
        applicationId = "com.cookieejar.readingsguard.sample"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation(project(":library"))
}
