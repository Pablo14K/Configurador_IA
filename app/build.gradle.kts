plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "ia.configurador.app"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        applicationId = "ia.configurador.app"
        minSdk = 26
        targetSdk = 37
        versionCode = 24
        versionName = "0.16.0"
    }

    // Uso cerrado (decisión del usuario, 01/12/2026): sin clave propia, la versión de publicación se firma con la clave de
    // depuración de la máquina que compila (se desinstala la app antes de cada actualización). Si algún día existe una
    // clave, va en estas variables de entorno, nunca en el código.
    val almacenFirma = System.getenv("FIRMA_ALMACEN")
    signingConfigs {
        if (almacenFirma != null) {
            create("publicacion") {
                storeFile = file(almacenFirma)
                storePassword = System.getenv("FIRMA_CLAVE_ALMACEN")
                keyAlias = System.getenv("FIRMA_ALIAS")
                keyPassword = System.getenv("FIRMA_CLAVE")
            }
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.getByName(if (almacenFirma != null) "publicacion" else "debug")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    // Lint revisa que ni la app ni el motor usen APIs que no existen en las versiones de Android que se admiten
    // (minSdk 26): las pruebas corren sobre el Java de la computadora y no lo ven. ./gradlew :app:lintDebug
    lint {
        checkDependencies = true
        error += "NewApi"
        abortOnError = true
    }

    // Capturas de pantalla en la JVM (Robolectric + Roborazzi): se ve la interfaz sin emulador.
    // ./gradlew :app:testDebugUnitTest  → app/build/outputs/roborazzi/*.png
    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            all {
                it.systemProperty("roborazzi.test.record", "true")
                // Robolectric baja android-all en la primera corrida: del mismo espejo, por el límite de Maven Central.
                it.systemProperty("robolectric.dependency.repo.url", "https://maven-central.storage-download.googleapis.com/maven2")
            }
        }
    }
}

dependencies {
    implementation(project(":motor"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.kotlinx.serialization.json)
    // Generar y leer códigos QR para compartir configuraciones sin Internet (Java puro, sin permisos).
    implementation(libs.zxing.core)

    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons)
    implementation(libs.compose.ui.tooling.preview)
    debugImplementation(libs.compose.ui.tooling)
    debugImplementation(libs.compose.ui.test.manifest)

    testImplementation(libs.junit4)
    testImplementation(libs.robolectric)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
    testImplementation(platform(libs.compose.bom))
    testImplementation(libs.compose.ui.test.junit4)
    testImplementation(libs.kotlinx.coroutines.test)
}
