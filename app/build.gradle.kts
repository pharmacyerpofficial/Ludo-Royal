import com.google.gms.googleservices.GoogleServicesPlugin.MissingGoogleServicesStrategy
import java.util.Properties

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.google.devtools.ksp)
  alias(libs.plugins.secrets)
  alias(libs.plugins.google.services)
}

android {
  namespace = "com.example"
  compileSdk { version = release(36) { minorApiLevel = 1 } }

  defaultConfig {
    applicationId = "com.aistudio.ludoroyale.kvnxqp"
    minSdk = 24
    targetSdk = 36
    val resolvedVersionCode = (project.findProperty("appVersionCode") as? String)?.toIntOrNull()
      ?: System.getenv("APP_VERSION_CODE")?.toIntOrNull()
      ?: 1
    val resolvedVersionName = (project.findProperty("appVersionName") as? String)?.takeIf { it.isNotBlank() }
      ?: System.getenv("APP_VERSION_NAME")?.takeIf { it.isNotBlank() }
      ?: "1.0"
    versionCode = resolvedVersionCode
    versionName = resolvedVersionName

    val envProps = Properties().apply {
      val envFile = rootProject.file(".env")
      if (envFile.exists()) {
        envFile.inputStream().use(::load)
      }
    }
    fun rawSecret(key: String): String? =
      ((project.findProperty(key) as? String)
        ?: envProps.getProperty(key)
        ?: System.getenv(key))
        ?.trim()
        ?.trim('"', '\'')
        ?.takeIf { it.isNotBlank() }

    val admobAppIdRegex = Regex("^ca-app-pub-\\d{16}~\\d{10}$")
    val admobAdUnitRegex = Regex("^ca-app-pub-\\d{16}/\\d{10}$")
    val testAdMobAppId = "ca-app-pub-3940256099942544~3347511713"
    val testRewardedUnitId = "ca-app-pub-3940256099942544/5224354917"
    val testInterstitialUnitId = "ca-app-pub-3940256099942544/1033173712"

    val rawAppId = rawSecret("ADMOB_APP_ID")
    val resolvedAdMobAppId = if (rawAppId != null && admobAppIdRegex.matches(rawAppId)) {
      rawAppId
    } else {
      if (rawAppId != null) {
        logger.warn("Invalid ADMOB_APP_ID format; expected ca-app-pub-XXXXXXXXXXXXXXXX~YYYYYYYYYY. Falling back to Google sample test App ID.")
      }
      testAdMobAppId
    }

    val rawRewardedId = rawSecret("ADMOB_REWARDED_AD_UNIT_ID")
    val resolvedRewardedUnitId = if (rawRewardedId != null && admobAdUnitRegex.matches(rawRewardedId)) {
      rawRewardedId
    } else {
      if (rawRewardedId != null) {
        logger.warn("Invalid ADMOB_REWARDED_AD_UNIT_ID format; expected ca-app-pub-XXXXXXXXXXXXXXXX/YYYYYYYYYY. Falling back to Google sample test ID.")
      }
      testRewardedUnitId
    }

    val rawInterstitialId = rawSecret("ADMOB_INTERSTITIAL_AD_UNIT_ID")
    val resolvedInterstitialUnitId = if (rawInterstitialId != null && admobAdUnitRegex.matches(rawInterstitialId)) {
      rawInterstitialId
    } else {
      if (rawInterstitialId != null) {
        logger.warn("Invalid ADMOB_INTERSTITIAL_AD_UNIT_ID format; expected ca-app-pub-XXXXXXXXXXXXXXXX/YYYYYYYYYY. Falling back to Google sample test ID.")
      }
      testInterstitialUnitId
    }

    manifestPlaceholders["ADMOB_APP_ID"] = resolvedAdMobAppId
    buildConfigField("String", "ADMOB_APP_ID", "\"$resolvedAdMobAppId\"")
    buildConfigField("String", "ADMOB_REWARDED_AD_UNIT_ID", "\"$resolvedRewardedUnitId\"")
    buildConfigField("String", "ADMOB_INTERSTITIAL_AD_UNIT_ID", "\"$resolvedInterstitialUnitId\"")
    buildConfigField(
      "boolean",
      "ADMOB_USING_TEST_IDS",
      (resolvedAdMobAppId == testAdMobAppId).toString(),
    )

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
  }

  // Do not remove or modify these signingConfigs. They are necessary for building, installing,
  // and updating Android apps in AI Studio.
  signingConfigs {
    create("release") {
      val keystorePath = System.getenv("KEYSTORE_PATH") ?: "${rootDir}/my-upload-key.jks"
      storeFile = file(keystorePath)
      storePassword = System.getenv("STORE_PASSWORD")
      keyAlias = "upload"
      keyPassword = System.getenv("KEY_PASSWORD")
    }
    create("debugConfig") {
      storeFile = file("${rootDir}/debug.keystore")
      storePassword = "android"
      keyAlias = "androiddebugkey"
      keyPassword = "android"
    }
  }

  buildTypes {
    release {
      isCrunchPngs = false
      isMinifyEnabled = true
      isShrinkResources = true
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      // Do not remove or modify this signingConfig assignment. It is necessary for Android apps in
      // AI Studio.
      signingConfig = signingConfigs.getByName("release")
    }
    debug {
      // Do not remove or modify this signingConfig assignment. It is necessary for Android apps in
      // AI Studio.
      signingConfig = signingConfigs.getByName("debugConfig")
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
  testOptions {
    unitTests {
      isIncludeAndroidResources = true
      all {
        val preseededDir = file("/home/appuser/.m2/repository/org/robolectric/android-all-instrumented/16-robolectric-13921718-i7")
        if (preseededDir.exists()) {
          it.systemProperty("robolectric.offline", "true")
          it.systemProperty("robolectric.dependency.dir", preseededDir.absolutePath)
        }
      }
    }
  }
  dependenciesInfo {
    includeInApk = false
    includeInBundle = true
  }
}

// Configure the Secrets Gradle Plugin to use .env and .env.example files
// to match the convention used in Web projects.
secrets {
  propertiesFileName = ".env"
  defaultPropertiesFileName = ".env.example"
  ignoreList.add("FIREBASE_APPCHECK_DEBUG_TOKEN")
  ignoreList.add("ENFORCE_APP_CHECK")
  ignoreList.add("ADMIN_OWNER_EMAIL")
  ignoreList.add("ADMOB_APP_ID")
  ignoreList.add("ADMOB_REWARDED_AD_UNIT_ID")
  ignoreList.add("ADMOB_INTERSTITIAL_AD_UNIT_ID")
}

if (!file("google-services.json").exists()) {
  logger.warn("app/google-services.json is missing. Add app/google-services.json to enable Firebase Auth and Firestore.")
  googleServices { missingGoogleServicesStrategy = MissingGoogleServicesStrategy.WARN }
}

val verifyGoogleServicesWebClient = tasks.register("verifyGoogleServicesWebClient") {
  val gsFile = file("google-services.json")
  doLast {
    if (!gsFile.exists()) {
      logger.warn("app/google-services.json is missing; default_web_client_id will not be generated. Google Sign-In requires app/google-services.json with an OAuth client_type 3 entry.")
    } else if (!gsFile.readText().contains("\"client_type\": 3") && !gsFile.readText().contains("\"client_type\":3")) {
      logger.warn("app/google-services.json does not contain a Web OAuth client (client_type: 3); default_web_client_id will not be generated.")
    }
  }
}
tasks.named("preBuild").configure { dependsOn(verifyGoogleServicesWebClient) }

// Some unused dependencies are commented out below instead of being removed.
// This makes it easy to add them back in the future if needed.
dependencies {
  implementation(platform(libs.androidx.compose.bom))
  implementation(platform(libs.firebase.bom))
  // implementation(libs.accompanist.permissions)
  implementation(libs.androidx.activity.compose)
  // implementation(libs.androidx.camera.camera2)
  // implementation(libs.androidx.camera.core)
  // implementation(libs.androidx.camera.lifecycle)
  // implementation(libs.androidx.camera.view)
  implementation(libs.androidx.compose.material.icons.core)
  implementation(libs.androidx.compose.material.icons.extended)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.graphics)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.datastore.preferences)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  // implementation(libs.androidx.navigation.compose)
  // implementation(libs.androidx.room.ktx)
  // implementation(libs.androidx.room.runtime)
  // implementation(libs.coil.compose)
  // implementation(libs.converter.moshi)
  // implementation(libs.firebase.ai)
  // Uncomment to use Firestore:
  implementation(libs.firebase.firestore)

  // Uncomment ALL FOUR of the following dependencies together to use Firebase Auth and Google
  // Sign-In via Credential Manager:
  implementation(libs.firebase.auth)
  implementation(libs.androidx.credentials)
  implementation(libs.androidx.credentials.play.services)
  implementation(libs.googleid)
  implementation(libs.firebase.appcheck.playintegrity)
  debugImplementation(libs.firebase.appcheck.debug)
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.kotlinx.coroutines.core)
  implementation(libs.play.services.ads)
  // implementation(libs.logging.interceptor)
  // implementation(libs.moshi.kotlin)
  implementation(libs.okhttp)
  // implementation(libs.play.services.location)
  // implementation(libs.retrofit)
  testImplementation(libs.androidx.compose.ui.test.junit4)
  testImplementation(libs.androidx.core)
  testImplementation(libs.androidx.junit)
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  testImplementation(libs.robolectric)
  androidTestImplementation(platform(libs.androidx.compose.bom))
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  androidTestImplementation(libs.androidx.espresso.core)
  androidTestImplementation(libs.androidx.junit)
  androidTestImplementation(libs.androidx.runner)
  debugImplementation(libs.androidx.compose.ui.test.manifest)
  debugImplementation(libs.androidx.compose.ui.tooling)
  // "ksp"(libs.androidx.room.compiler)
  // "ksp"(libs.moshi.kotlin.codegen)
}
