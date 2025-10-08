// E:/6712247031/FRIENDSFIND2.1/settings.gradle.kts

pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        maven { url = uri("https://jitpack.io") }
        // ******** ลบบรรทัดนี้ทิ้งไปเลยครับ ********
        // maven { url = uri("https://linkedin.bintray.com/maven") }
        // *******************************************
    }
}

rootProject.name = "AppFiendsfind"
include(":app")
