import java.util.Properties
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.compose.compiler)
  alias(libs.plugins.kotlin.serialization)
  alias(libs.plugins.ksp)
}

val localProps = Properties().apply {
  val file = rootProject.file("local.properties")
  if (file.exists()) {
    file.inputStream().use { load(it) }
  }
}
val defaultGeminiKey: String = (
  localProps.getProperty("GEMINI_API_KEY")?.trim()?.takeIf { it.isNotEmpty() }
    ?: System.getenv("GEMINI_API_KEY")?.trim().orEmpty()
  )
  .replace("\\", "\\\\")
  .replace("\"", "\\\"")

val usePlayUploadKey = project.hasProperty("usePlayUploadKey")
val runNumber = System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull() ?: 1

android {
  namespace = "com.dawai.app"
  compileSdk = 36

  defaultConfig {
    applicationId = "com.dawai.app"
    minSdk = 26
    targetSdk = 35
    versionCode = runNumber
    versionName = "1.$runNumber"
    buildConfigField("String", "GEMINI_API_KEY", "\"$defaultGeminiKey\"")
    buildConfigField("boolean", "IS_PLAY_BUNDLE", if (usePlayUploadKey) "true" else "false")
  }

  signingConfigs {
    create("release") {
      val playKeystoreFile = file("play_upload.keystore")
      val releaseKeystoreFile = file("release.keystore")
      if (usePlayUploadKey && playKeystoreFile.exists()) {
        storeFile = playKeystoreFile
        storePassword = System.getenv("PLAY_UPLOAD_STORE_PASSWORD")?.takeIf { it.isNotBlank() } ?: "dawai_upload_2026"
        keyAlias = System.getenv("PLAY_UPLOAD_KEY_ALIAS")?.takeIf { it.isNotBlank() } ?: "dawai_upload_key"
        keyPassword = System.getenv("PLAY_UPLOAD_KEY_PASSWORD")?.takeIf { it.isNotBlank() } ?: "dawai_upload_2026"
      } else if (releaseKeystoreFile.exists()) {
        storeFile = releaseKeystoreFile
        storePassword = System.getenv("RELEASE_STORE_PASSWORD")?.takeIf { it.isNotBlank() } ?: "dawai2026"
        keyAlias = System.getenv("RELEASE_KEY_ALIAS")?.takeIf { it.isNotBlank() } ?: "dawai_release_key"
        keyPassword = System.getenv("RELEASE_KEY_PASSWORD")?.takeIf { it.isNotBlank() } ?: "dawai2026"
      }
    }
  }

  sourceSets {
    getByName("release") {
      manifest.srcFile(
        if (usePlayUploadKey) "src/playRelease/AndroidManifest.xml"
        else "src/directRelease/AndroidManifest.xml"
      )
    }
  }

  buildTypes {
    release {
      isDebuggable = false
      isMinifyEnabled = true
      isShrinkResources = true
      signingConfig = signingConfigs.getByName("release")
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      ndk {
        debugSymbolLevel = "SYMBOL_TABLE"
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
      excludes += setOf(
        "/META-INF/{AL2.0,LGPL2.1}",
        "META-INF/DEPENDENCIES",
        "META-INF/LICENSE*",
        "META-INF/NOTICE*",
        "DebugProbesKt.bin"
      )
    }
  }
}

kotlin {
  compilerOptions {
    jvmTarget.set(JvmTarget.JVM_17)
  }
}

dependencies {
  val composeBom = platform(libs.androidx.compose.bom)
  implementation(composeBom)
  androidTestImplementation(composeBom)

  // Core Android dependencies
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.activity.compose)
  implementation(libs.androidx.fragment.ktx)
  implementation(libs.androidx.exifinterface)

  // Arch Components
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.viewmodel.compose)

  // Compose
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.material.icons.extended)
  debugImplementation(libs.androidx.compose.ui.tooling)

  // Room Local Database
  implementation(libs.androidx.room.runtime)
  implementation(libs.androidx.room.ktx)
  ksp(libs.androidx.room.compiler)

  // Preferences DataStore
  implementation(libs.androidx.datastore.preferences)

  // Bundled Jetpack CameraX (zero Google Play dynamic module dependency)
  implementation(libs.androidx.camera.core)
  implementation(libs.androidx.camera.camera2)
  implementation(libs.androidx.camera.lifecycle)
  implementation(libs.androidx.camera.view)

  // Networking & Serialization
  implementation(libs.okhttp)
  implementation(libs.kotlinx.serialization.json)
  implementation(libs.kotlinx.coroutines.android)

  // Images & Google Play In-App Updates
  implementation(libs.coil.compose)
  implementation(libs.play.app.update.ktx)

  // Local Unit Tests
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)

  // Instrumented Tests
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  debugImplementation(libs.androidx.compose.ui.test.manifest)
  androidTestImplementation(libs.androidx.test.core)
  androidTestImplementation(libs.androidx.test.ext.junit)
  androidTestImplementation(libs.androidx.test.runner)
  androidTestImplementation(libs.androidx.test.espresso.core)
}
