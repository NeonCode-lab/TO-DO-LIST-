import java.util.Base64

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Nomor build naik otomatis di GitHub Actions, jadi update selalu dianggap lebih baru.
val runNumber = System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull() ?: 1

// Kunci tanda tangan tetap (disimpan sebagai teks base64) supaya setiap APK
// bisa menimpa versi lama tanpa uninstall, dan data aplikasi tidak hilang.
val keystoreText = rootProject.file("signing/todo.keystore.b64")
val keystoreOut = layout.buildDirectory.file("signing/todo.keystore").get().asFile

android {
    namespace = "com.example.todo"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.example.todo"
        minSdk = 26
        targetSdk = 35
        versionCode = runNumber
        versionName = "1.0.$runNumber"
    }

    signingConfigs {
        create("todo") {
            if (keystoreText.exists()) {
                keystoreOut.parentFile.mkdirs()
                keystoreOut.writeBytes(Base64.getDecoder().decode(keystoreText.readText().trim()))
                storeFile = keystoreOut
                storePassword = "todoapp123"
                keyAlias = "todo"
                keyPassword = "todoapp123"
            }
        }
    }

    buildTypes {
        debug {
            if (keystoreText.exists()) signingConfig = signingConfigs.getByName("todo")
        }
        release {
            isMinifyEnabled = false
            if (keystoreText.exists()) signingConfig = signingConfigs.getByName("todo")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.10.01")
    implementation(composeBom)
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.datastore:datastore-preferences:1.1.1")
}
