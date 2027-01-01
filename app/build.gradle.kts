plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}

val licensePublicKey = providers.gradleProperty("PF_LICENSE_PUBLIC_KEY")
    .orElse(providers.environmentVariable("PF_LICENSE_PUBLIC_KEY"))
    .orElse("")
    .get()
require(licensePublicKey.matches(Regex("[A-Za-z0-9+/=]*"))) {
    "PF_LICENSE_PUBLIC_KEY must be Base64 encoded."
}
if (licensePublicKey.isBlank()) {
    logger.warn(
        "PF_LICENSE_PUBLIC_KEY is empty; license activation is disabled and the app will remain ReadOnly."
    )
}

android {
    namespace = "com.monoinfinito.precofacil"
    compileSdk = 35

    sourceSets {
        getByName("main") {
            java.srcDirs(
                "src/main/java",
                "../core/constants",
                "../core/domain",
                "../core/validation",
                "../data/src/main/java",
                "../export",
                "../feature/src/main/java"
            )
            res.srcDirs(
                "src/main/res",
                "../export/src/main/res"
            )
        }
    }

    defaultConfig {
        applicationId = "com.monoinfinito.precofacil"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"
        buildConfigField("String", "PF_LICENSE_PUBLIC_KEY", "\"$licensePublicKey\"")
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    val roomVersion = "2.6.1"

    implementation(project(":core:licensing"))
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.navigation:navigation-compose:2.8.5")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")

    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")

    implementation("androidx.room:room-runtime:$roomVersion")
    implementation("androidx.room:room-ktx:$roomVersion")
    ksp("androidx.room:room-compiler:$roomVersion")

    implementation("androidx.datastore:datastore-preferences:1.1.1")
    implementation("androidx.security:security-crypto:1.1.0-alpha06")

    testImplementation("junit:junit:4.13.2")
}
