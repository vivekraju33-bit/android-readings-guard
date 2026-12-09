plugins {
    id("com.android.library")
    id("maven-publish")
}

group = "com.github.vivekraju33-bit"
version = "0.1.0"

android {
    namespace = "com.cookieejar.readingsguard"
    compileSdk = 36
    defaultConfig {
        minSdk = 26
        consumerProguardFiles("consumer-rules.pro")
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    lint { abortOnError = true }
    publishing { singleVariant("release") { withSourcesJar() } }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
}

afterEvaluate {
    publishing {
        publications {
            create<MavenPublication>("release") {
                from(components["release"])
                artifactId = "android-readings-guard"
                pom {
                    name.set("android-readings-guard")
                    description.set("Keeps background readings going on Android phones that stop background apps.")
                    licenses { license { name.set("Apache-2.0"); url.set("https://www.apache.org/licenses/LICENSE-2.0") } }
                }
            }
        }
    }
}
