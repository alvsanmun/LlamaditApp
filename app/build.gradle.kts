import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.launcherfacil.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.launcherfacil.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 14
        versionName = "1.9.2"
        // Servidor de actualizaciones por internet (update/Updater.kt): la carpeta donde
        // están version.json y los APK. Se pone en gradle.properties (o con -P al compilar);
        // vacío = sin actualizaciones por internet.
        buildConfigField("String", "UPDATE_URL", "\"${providers.gradleProperty("llamaditapp.updateUrl").getOrElse("")}\"")
        // Solo para probar actualizaciones: compilar con otro número de versión (-Pllamaditapp.versionCode=…).
        providers.gradleProperty("llamaditapp.versionCode").orNull?.let { versionCode = it.toInt() }
        providers.gradleProperty("llamaditapp.versionName").orNull?.let { versionName = it }
    }

    // Firma de la versión final: datos en keystore.properties (fuera de git).
    val keystoreFile = rootProject.file("keystore.properties")
    val keystore = Properties().apply { if (keystoreFile.exists()) keystoreFile.inputStream().use { load(it) } }
    signingConfigs {
        if (keystoreFile.exists()) {
            create("release") {
                storeFile = rootProject.file(keystore.getProperty("storeFile"))
                storePassword = keystore.getProperty("storePassword")
                keyAlias = keystore.getProperty("keyAlias")
                keyPassword = keystore.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.findByName("release")
        }
        // La versión de pruebas también se firma con la clave final (si está disponible):
        // así se puede instalar encima de la versión final en el móvil y seguir probando.
        debug {
            signingConfigs.findByName("release")?.let { signingConfig = it }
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
        buildConfig = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    // Radio por internet (Media3 / ExoPlayer, Apache 2.0). HLS: algunas emisoras (Onda Cero…) emiten así.
    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.media3.exoplayer.hls)
    // Cámara propia, con solo los botones justos (CameraX, Apache 2.0).
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.view)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.firestore)
    implementation(libs.kotlinx.coroutines.play.services)
    implementation(libs.zxing.core)
    debugImplementation(libs.androidx.ui.tooling)
}
