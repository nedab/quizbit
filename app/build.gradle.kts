import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp) // KSP für Room- und Hilt-Compiler
    alias(libs.plugins.hilt)
    alias(libs.plugins.kotlin.serialization) // @Serializable für type-safe NavKeys
    alias(libs.plugins.detekt) // Static Analysis (Kotlin), Build-Tool – Task: :app:detekt
    alias(libs.plugins.dokka) // API-Doku aus KDoc – Task: :app:dokkaHtml (Phase 6)
}

// Dokka: Doku nur aus unserem Paket, Ausgabe nach build/dokka/
dokka {
    moduleName.set("Lernkarten-Quiz")
}

// detekt 2.0-alpha (dev.detekt): läuft auf JDK 25+. Eigene Config mit begründeten Ausnahmen.
detekt {
    buildUponDefaultConfig = true
    config.setFrom(files("config/detekt/detekt.yml"))
}

tasks.withType<dev.detekt.gradle.Detekt>().configureEach {
    jvmTarget = "11" // passend zu compileOptions
    // erst report-only: Findings nicht failen, wir triagieren (Reports: app/build/reports/detekt/)
    ignoreFailures = true
}

// Room exportiert das DB-Schema nach app/schemas (für Migrationstests).
ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

android {
    namespace = "com.example.android_app_test_v1"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.android_app_test_v1"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        // Keystore liegt AUSSERHALB des Repos; Zugangsdaten in keystore.properties (gitignored, nie committen!).
        // Ohne keystore.properties baut der Release unsigned (ok für lokale Tests/CI-Gate).
        val keystoreProps = File(rootProject.projectDir, "keystore.properties")
        if (keystoreProps.exists()) {
            val props = Properties().apply { load(keystoreProps.inputStream()) }
            create("release") {
                storeFile = File(rootProject.projectDir, props.getProperty("storeFile"))
                storePassword = props.getProperty("storePassword")
                keyAlias = props.getProperty("keyAlias")
                keyPassword = props.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            // R8/minify + shrinkResources (Phase 5); Keep-Regeln in proguard-rules.pro
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            val keystoreProps = File(rootProject.projectDir, "keystore.properties")
            if (keystoreProps.exists()) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    // WindowSizeClass für adaptive Layouts (Tablet: zweispaltig/Zentrierung, statt gestrecktes Phone-Layout)
    implementation(libs.androidx.compose.material3.windowsizeclass)
    implementation(libs.androidx.compose.material.icons.core) // Icons.Default.* (Apache-2.0)
    implementation(libs.androidx.compose.animation) // animateColorAsState fürs Feedback-Faden
    // QR-Transfer (Stufe 1): zxing für QR encode/decode, CameraX fürs Scannen (beide Apache-2.0)
    implementation(libs.zxing.core)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.view)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    // Persistenz: SQLite via Room (Apache-2.0)
    implementation(libs.androidx.room.runtime)
    ksp(libs.androidx.room.compiler)
    // App-Einstellungen: Jetpack DataStore (Apache-2.0)
    implementation(libs.androidx.datastore.preferences)
    // Type-Safe Navigation 3 zwischen den Screens (Apache-2.0)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.androidx.lifecycle.viewmodel.navigation3)
    implementation(libs.kotlinx.serialization.core)
    // Hilt (Dependency Injection, Apache-2.0)
    implementation(libs.hilt.android)
    implementation(libs.hilt.navigation.compose) // hiltViewModel()
    ksp(libs.hilt.compiler)
    testImplementation(libs.junit)
    testImplementation(libs.mockk)
    testImplementation(libs.turbine)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.androidx.room.testing)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}