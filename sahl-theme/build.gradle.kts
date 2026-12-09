plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.android")
}

val catalog = layout.projectDirectory.file("../union-catalog.json")
val catalogAssets = layout.buildDirectory.dir("generated/union-assets")
val copyCatalog = tasks.register<Sync>("copyUnionCatalog") {
    from(catalog)
    into(catalogAssets)
}

tasks.named("preBuild") {
    dependsOn(copyCatalog)
}

android {
    namespace = "com.sahl.theme"
    compileSdk = 35

    defaultConfig {
        minSdk = 26
    }

    sourceSets["main"].assets.srcDir(catalogAssets)
    sourceSets["test"].resources.srcDir(catalogAssets)
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
}
