import org.gradle.kotlin.dsl.implementation

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization)

}

buildscript {
    repositories {
        // Maven Central の Google Cloud Storage ミラーを先に見る (CI で Maven Central が 429 を返すことがあるため)
        maven("https://maven-central.storage-download.googleapis.com/maven2/")
        mavenCentral()
    }

    dependencies {
        classpath("org.jetbrains.kotlin:kotlin-gradle-plugin:2.5.0")
    }
}

repositories {
    // Maven Central の Google Cloud Storage ミラーを先に見る (CI で Maven Central が 429 を返すことがあるため)
    maven("https://maven-central.storage-download.googleapis.com/maven2/")
    mavenCentral()
}

dependencies {
    implementation(gradleApi())
    implementation(localGroovy())
    implementation(libs.kotlinx.serialization.json)
    implementation("com.google.code.gson:gson:2.15.0")

}

