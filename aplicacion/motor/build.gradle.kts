plugins {
    id("com.android.lint")
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    jvmToolchain(21)
}

dependencies {
    implementation(libs.kotlinx.serialization.json)
    testImplementation(kotlin("test"))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.test {
    useJUnitPlatform()
}

// El catálogo de skills vive en la carpeta `skills/` de la raíz del repositorio (pedido del usuario, 01/12/2026): se
// empaqueta como recurso `catalogo/skills_terceros.json`, igual que antes, y es el mismo archivo que la app baja con
// «Buscar catálogo nuevo».
// El catálogo de skills ya no se empaqueta (pedido del usuario, 06/12/2026): la app lo baja del repositorio.
