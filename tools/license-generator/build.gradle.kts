plugins {
    kotlin("jvm") version "2.0.21"
    application
}

repositories {
    mavenCentral()
}

dependencies {
    testImplementation(kotlin("test-junit"))
}

kotlin {
    jvmToolchain(17)
    sourceSets.main {
        kotlin.srcDir("../../core/licensing/src/main/kotlin")
    }
}

application {
    mainClass.set("com.monoinfinito.precofacil.licensegenerator.LicenseGeneratorMainKt")
}
