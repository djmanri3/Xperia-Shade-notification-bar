plugins { id("com.android.application") }
android {
    buildFeatures { aidl = true }
    namespace = "dev.retro.xperiashade"
    compileSdk = 37
    defaultConfig {
        applicationId = "dev.retro.xperiashade"
        minSdk = 31
        targetSdk = 37
        versionCode = 12
        versionName = "1.0.11"
        testInstrumentationRunner = "dev.retro.xperiashade.SmokeInstrumentation"
    }
    buildTypes {
        release {
            isMinifyEnabled = false
            // Local, installable build. Replace with your own signingConfig for distribution.
            signingConfig = signingConfigs.getByName("debug")
        }
    }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    lint { abortOnError = true }
}
kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }
