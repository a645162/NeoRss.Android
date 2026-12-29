plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.compose.compiler)
  alias(libs.plugins.kotlin.serialization)
}

// google-services.json is supplied by the maintainer (Firebase project) and is
// git-ignored. Applying the plugin only when the file exists keeps the project
// buildable (and CI-friendly) without Google Play services credentials.
if (file("google-services.json").exists()) {
  apply(plugin = "com.google.gms.google-services")
}

android {
  namespace = "cn.konghaomin.neorss"
  compileSdk = 37
  compileSdkMinor = 2
  defaultConfig {
    applicationId = "cn.konghaomin.neorss"
    minSdk = 24
    targetSdk = 37
    versionCode = 2
    versionName = "0.2.0"

    // JPush unified domestic channels: pass `-Pneorss.jpush.appKey=...` (and
    // optionally `-Pneorss.jpush.channel=...`) at build time instead of
    // committing keys. Empty means JPush stays disabled at runtime.
    val jpushAppKey = (project.findProperty("neorss.jpush.appKey") as String?)?.trim().orEmpty()
    val jpushChannel = (project.findProperty("neorss.jpush.channel") as String?)?.trim().orEmpty()
    buildConfigField("String", "JPUSH_APPKEY", "\"$jpushAppKey\"")
    manifestPlaceholders["JPUSH_PKGNAME"] = "cn.konghaomin.neorss"
    manifestPlaceholders["JPUSH_APPKEY"] = jpushAppKey.ifBlank { "000000000000000000000000" }
    manifestPlaceholders["JPUSH_CHANNEL"] = jpushChannel.ifBlank { "developer-default" }

    // Vendor channel credentials for JPush unified push. All optional: blank
    // values keep the corresponding channel inactive. Pass via
    // `-Pneorss.push.<vendor>.<key>=...` or gradle.properties (git-ignored).
    fun prop(name: String): String = (project.findProperty(name) as String?)?.trim().orEmpty()
    manifestPlaceholders["HUAWEI_APPID"] = prop("neorss.push.huawei.appId")
    manifestPlaceholders["XIAOMI_APPID"] = prop("neorss.push.xiaomi.appId")
    manifestPlaceholders["XIAOMI_APPKEY"] = prop("neorss.push.xiaomi.appKey")
    manifestPlaceholders["OPPO_APPID"] = prop("neorss.push.oppo.appId")
    manifestPlaceholders["OPPO_APPKEY"] = prop("neorss.push.oppo.appKey")
    manifestPlaceholders["OPPO_APPSECRET"] = prop("neorss.push.oppo.appSecret")
    manifestPlaceholders["VIVO_APPID"] = prop("neorss.push.vivo.appId")
    manifestPlaceholders["VIVO_APPKEY"] = prop("neorss.push.vivo.appKey")
    manifestPlaceholders["MEIZU_APPID"] = prop("neorss.push.meizu.appId")
    manifestPlaceholders["MEIZU_APPKEY"] = prop("neorss.push.meizu.appKey")
    manifestPlaceholders["HONOR_APPID"] = prop("neorss.push.honor.appId")
  }

  signingConfigs {
    create("release") {
      val storePath = System.getenv("NEORSS_KEYSTORE_FILE")
      if (!storePath.isNullOrBlank() && file(storePath).exists()) {
        storeFile = file(storePath)
        storePassword = System.getenv("NEORSS_KEYSTORE_PASSWORD")
        keyAlias = System.getenv("NEORSS_KEY_ALIAS")
        keyPassword = System.getenv("NEORSS_KEY_PASSWORD")
      }
    }
  }

  buildTypes {
    release {
      isMinifyEnabled = true
      isShrinkResources = true
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      if (System.getenv("NEORSS_KEYSTORE_FILE").isNullOrBlank().not()) {
        signingConfig = signingConfigs.getByName("release")
      }
    }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
  }
  buildFeatures {
    compose = true
    aidl = false
    buildConfig = true
    shaders = false
  }

  packaging {
    resources {
      excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
  }
}

kotlin {
  jvmToolchain(17)
}

dependencies {
  val composeBom = platform(libs.androidx.compose.bom)
  implementation(composeBom)
  androidTestImplementation(composeBom)

  // Core Android dependencies
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.activity.compose)

  // Arch Components
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.viewmodel.compose)

  // Compose (Material 3 Expressive + adaptive navigation)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.material.icons.core)
  implementation(libs.androidx.compose.material3.adaptive)
  implementation(libs.androidx.compose.material3.adaptive.navigation.suite)
  // Tooling
  debugImplementation(libs.androidx.compose.ui.tooling)
  // Instrumented tests
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  debugImplementation(libs.androidx.compose.ui.test.manifest)

  // Local tests: jUnit, coroutines, Android runner
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)

  // Instrumented tests: jUnit rules and runners
  androidTestImplementation(libs.androidx.test.core)
  androidTestImplementation(libs.androidx.test.ext.junit)
  androidTestImplementation(libs.androidx.test.runner)
  androidTestImplementation(libs.androidx.test.espresso.core)

  // Networking
  implementation(libs.okhttp)
  implementation(libs.kotlinx.serialization.json)

  // Images
  implementation(libs.coil.compose)
  implementation(libs.coil.network.okhttp)

  // Push: Google Play services (FCM) + JPush unified domestic vendor channels
  implementation(platform(libs.firebase.bom))
  implementation(libs.firebase.messaging)
  implementation(libs.jcore)
  implementation(libs.jpush)
  implementation(libs.jpush.huawei)
  implementation(libs.jpush.xiaomi)
  implementation(libs.jpush.oppo)
  implementation(libs.jpush.vivo)
  implementation(libs.jpush.meizu)
  implementation(libs.jpush.honor)

  // Navigation
  implementation(libs.androidx.navigation3.ui)
  implementation(libs.androidx.navigation3.runtime)
  implementation(libs.androidx.lifecycle.viewmodel.navigation3)
}
