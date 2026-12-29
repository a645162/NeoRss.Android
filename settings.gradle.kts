// Maven Central (repo.maven.apache.org) answers HTTP 403 from this machine, and
// plugins.gradle.org redirects Central-hosted artifacts back to it. The Aliyun
// mirrors are therefore listed first; the standard repositories stay below as a
// fallback for anything the mirrors do not carry.
pluginManagement {
  repositories {
    maven { url = uri("https://maven.aliyun.com/repository/public") }
    maven { url = uri("https://maven.aliyun.com/repository/gradle-plugin") }
    google {
      content {
        includeGroupByRegex("androidx.*")
        includeGroupByRegex("com\\.android.*")
        includeGroupByRegex("com\\.google.*")
      }
    }
    mavenCentral()
    gradlePluginPortal()
  }
}

dependencyResolutionManagement {
  repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
  repositories {
    maven { url = uri("https://maven.aliyun.com/repository/public") }
    maven { url = uri("https://maven.aliyun.com/repository/google") }
    // Vendor push channel SDKs pulled transitively by the JPush plugins.
    maven { url = uri("https://developer.huawei.com/repo/") }
    maven { url = uri("https://developer.hihonor.com/repo/") }
    google {
      content {
        includeGroupByRegex("androidx.*")
        includeGroupByRegex("com\\.android.*")
        includeGroupByRegex("com\\.google.*")
      }
    }
    mavenCentral()
  }
}

plugins {
  id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

rootProject.name = "NeoRss"

include(":app")
