import java.time.Duration
import java.util.Properties

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
}

android {
  namespace = "com.taha.azanquran.wear"
  compileSdk = 36

  defaultConfig {
    // Must match the handheld :app applicationId so Google Play Services Wearable Data Layer
    // can pair both apps and Google Play links them under the same store listing.
    applicationId = "com.taha.azanquran"
    minSdk = 30
    targetSdk = 36
    versionCode = 100010
    versionName = "3.1.1-wear"
  }

  val keystoreProps = Properties().apply {
    val propsFile = rootProject.file("keystore.properties")
    if (propsFile.isFile) {
      propsFile.inputStream().use { load(it) }
    }
  }
  val releaseKeystorePath = keystoreProps.getProperty("storeFile")?.takeIf { it.isNotBlank() }
    ?: System.getenv("KEYSTORE_PATH")?.takeIf { it.isNotBlank() }
    ?: "${rootDir}/my-upload-key.jks"
  val releaseKeystoreFile = rootProject.file(releaseKeystorePath)
  val releaseStorePassword = keystoreProps.getProperty("storePassword")?.takeIf { it.isNotBlank() }
    ?: System.getenv("STORE_PASSWORD")?.takeIf { it.isNotBlank() }
  val releaseKeyAlias = keystoreProps.getProperty("keyAlias")?.takeIf { it.isNotBlank() }
    ?: System.getenv("KEY_ALIAS")?.takeIf { it.isNotBlank() }
    ?: "upload"
  val releaseKeyPassword = keystoreProps.getProperty("keyPassword")?.takeIf { it.isNotBlank() }
    ?: System.getenv("KEY_PASSWORD")?.takeIf { it.isNotBlank() }
  val hasReleaseKeystore = releaseKeystoreFile.isFile &&
    !releaseStorePassword.isNullOrBlank() &&
    !releaseKeyPassword.isNullOrBlank()
  val customDebugKeystore = file("${rootDir}/debug.keystore")
  signingConfigs {
    create("release") {
      storeFile = releaseKeystoreFile
      storePassword = releaseStorePassword
      keyAlias = releaseKeyAlias
      keyPassword = releaseKeyPassword
    }
    if (customDebugKeystore.exists()) {
      create("debugConfig") {
        storeFile = customDebugKeystore
        storePassword = "android"
        keyAlias = "androiddebugkey"
        keyPassword = "android"
      }
    }
  }

  buildTypes {
    release {
      isMinifyEnabled = true
      isShrinkResources = true
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      if (hasReleaseKeystore) {
        signingConfig = signingConfigs.getByName("release")
      }
    }
    debug {
      if (customDebugKeystore.exists()) {
        signingConfig = signingConfigs.getByName("debugConfig")
      }
    }
  }

  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
  }

  buildFeatures {
    compose = true
    buildConfig = true
  }

  androidResources {
    localeFilters += listOf("en", "ar")
  }
}

tasks.withType<Test> {
  failFast = !System.getenv("CI").toBoolean()
  timeout.set(Duration.ofMinutes(2))
}

dependencies {
  implementation(platform(libs.androidx.compose.bom))
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.activity.compose)
  implementation(libs.androidx.fragment.ktx) // Required (>= 1.3.0) for ActivityResult lint check
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.graphics)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.compose.material.icons.extended)
  implementation(libs.androidx.wear.compose.material)
  implementation(libs.androidx.wear.compose.foundation)
  implementation(libs.androidx.wear.watchface.complications.data.source.ktx)
  implementation(libs.androidx.wear.tiles)
  implementation(libs.androidx.wear.protolayout)
  implementation(libs.androidx.wear.protolayout.material)
  implementation(libs.androidx.wear.protolayout.expression)
  implementation(libs.guava)
  implementation(libs.play.services.wearable)
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.kotlinx.coroutines.core)
  implementation(libs.kotlinx.coroutines.play.services)

  testImplementation(libs.junit)
  debugImplementation(libs.androidx.compose.ui.tooling)
}
