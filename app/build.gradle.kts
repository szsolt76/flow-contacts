plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "hu.flowcontacts"
    compileSdk = 35

    defaultConfig {
        applicationId = "hu.flowcontacts"
        minSdk = 29
        targetSdk = 35
        versionCode = 22
        versionName = "4.0-alpha3"
    }

    // Állandó aláíró kulcs: így minden build (debug és release) frissíthető egymásra.
    signingConfigs {
        create("flowcontacts") {
            storeFile = file("flowcontacts.jks")
            storePassword = System.getenv("FC_STORE_PASSWORD") ?: "flowcontacts-store"
            keyAlias = "flowcontacts"
            keyPassword = System.getenv("FC_KEY_PASSWORD") ?: "flowcontacts-store"
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("flowcontacts")
        }
        release {
            isMinifyEnabled = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.getByName("flowcontacts")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    implementation("io.coil-kt:coil-compose:2.7.0")
    // Valódi háttér-elmosás az üveg (Liquid Glass) stílushoz
    implementation("dev.chrisbanes.haze:haze:1.2.0")
    // A Compose könyvtárak előre lefordított (baseline) profiljainak telepítése → egyenletesebb görgetés
    implementation("androidx.profileinstaller:profileinstaller:1.4.1")
    debugImplementation("androidx.compose.ui:ui-tooling")
    testImplementation("junit:junit:4.13.2")
}
