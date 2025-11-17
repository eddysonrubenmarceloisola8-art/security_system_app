plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("com.google.gms.google-services") // Asegúrate de tener esto si usas Firebase
}

android {
    namespace = "com.example.smartagronutriapp"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.tuempresa.sistemaseguridadandroid"
        minSdk = 29
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    kotlinOptions {
        jvmTarget = "11"
    }

    // ✅ Permitir que los archivos .tflite no se compriman al compilar
    androidResources {
        noCompress += "tflite"
    }

    // ✅ Asegurar que se incluya correctamente la carpeta de assets
    sourceSets {
        getByName("main") {
            assets.srcDirs("src/main/assets")
        }
    }
    // --- NO HAY CONFIGURACIÓN DE REPOSITORIOS AQUÍ ---
}

dependencies {
    // 🔹 AndroidX y Material
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("com.google.android.material:material:1.12.0")
    implementation("androidx.activity:activity-ktx:1.9.0")
    implementation("androidx.constraintlayout:constraintlayout:2.1.4")

    // 🔹 Firebase (usando BoM)
    implementation(platform("com.google.firebase:firebase-bom:33.4.0"))
    implementation("com.google.firebase:firebase-auth-ktx")
    implementation("com.google.firebase:firebase-database-ktx")
    implementation("com.google.firebase:firebase-firestore:25.1.1")

    // 🔹 Librería de gráficos
    implementation("com.github.PhilJay:MPAndroidChart:3.1.0")

    // ✅ TensorFlow Lite (versiones correctas y estables)
    implementation("org.tensorflow:tensorflow-lite:2.14.0")
    implementation("org.tensorflow:tensorflow-lite-support:0.4.4")
    implementation("org.tensorflow:tensorflow-lite-task-vision:0.4.4")

    // 🔹 Testing
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.1.5")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.5.1")

    // ✅ WebSocket
    implementation("org.java-websocket:Java-WebSocket:1.5.4")

    // ✅ JSON (Gson)
    implementation("com.google.code.gson:gson:2.10.1")

    // ✅ CameraX Core
    implementation("androidx.camera:camera-core:1.3.4")
    // ✅ CameraX Camera2
    implementation("androidx.camera:camera-camera2:1.3.4")
    // ✅ CameraX Lifecycle
    implementation("androidx.camera:camera-lifecycle:1.3.4")
    // CameraX View (requerido para PreviewView)
    implementation("androidx.camera:camera-view:1.3.0")


    // ✅ Guava ListenableFuture (puede ser necesaria para otras cosas, mantenla)
    implementation("com.google.guava:listenablefuture:1.0")

    // --- DEPENDENCIAS DE MEDIAPIPE ELIMINADAS ---
    // implementation("com.google.mediapipe:facemesh:0.8.10.1")
    // implementation("com.google.mediapipe:image:0.8.10.1")
    // implementation("com.google.mediapipe:base:0.8.10.1")
    // --- FIN DEPENDENCIAS DE MEDIAPIPE ---


    implementation("com.google.mlkit:face-detection:16.1.5")
    implementation("com.google.mlkit:vision-common:17.1.0")


    // CameraX
    implementation("androidx.camera:camera-core:1.3.0")
// O la última versión compatible
    implementation("androidx.camera:camera-camera2:1.3.0")
// O la última versión compatible
    implementation("androidx.camera:camera-lifecycle:1.3.0")
// O la última versión compatible
    implementation("androidx.camera:camera-view:1.3.0")
// O la última versión compatible - ESTA ES LA CLAVE PARA PreviewView

    implementation("com.squareup.okhttp3:okhttp:4.12.0")
// O la versión más reciente
    implementation("com.google.code.gson:gson:2.10.1")
// O la versión más reciente
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
// Puedes usar la versión más reciente
    implementation("org.slf4j:slf4j-nop:2.0.9")


}