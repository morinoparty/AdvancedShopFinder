rootProject.name = "AdvancedShopFinder"

pluginManagement {
    repositories {
        // Maven Central の Google Cloud Storage ミラー。GitHub Actions から Maven Central に直接問い合わせると
        // 429 (Too Many Requests) で解決が止まることがあるため、先にミラーを見る
        maven("https://maven-central.storage-download.googleapis.com/maven2/")
        gradlePluginPortal()
        mavenCentral()
        maven("https://papermc.io/repo/repository/maven-public/")
    }
}
