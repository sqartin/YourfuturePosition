import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.Properties

// AdMob kimlikleri. Test sürümü her zaman Google'ın deneme reklamlarını kullanır (kendi
// reklamına tıklamak hesabı kapattırabilir). Yayın sürümü gradle.properties içindeki
// admob.appId ve admob.interstitialId değerlerini kullanır; boşsa derleme durur.
val testAdmobAppId = "ca-app-pub-3940256099942544~3347511713"
val testInterstitialId = "ca-app-pub-3940256099942544/1033173712"
val admobAppId = providers.gradleProperty("admob.appId").orNull?.trim().orEmpty()
val admobInterstitialId = providers.gradleProperty("admob.interstitialId").orNull?.trim().orEmpty()

// Test reklamlı yayın sürümü: gradle :app:bundleRelease -PtestAds=true
// Kapalı test ve kendi telefonunda denemek içindir; deneme reklamı gösterir, para kazandırmaz.
val testAds = providers.gradleProperty("testAds").orNull == "true"

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
    id("app.cash.paparazzi")
}

android {
    namespace = "com.yourfutureposition"
    compileSdk = 36

    defaultConfig {
        // Play Console'daki paket adı. Kodun paketi (namespace) ayrıdır ve değişmez.
        applicationId = "com.rapstargaming.gelecekpozisyonum"
        minSdk = 26
        targetSdk = 36
        // Test sürümünün numarası gerçek sürümden bir eksiktir: önce test sürümü, sonra gerçek
        // sürüm Play'e yüklenebilir. Yeni sürümde releaseCode'u 2 artır.
        val releaseCode = 3
        versionCode = if (testAds) releaseCode - 1 else releaseCode
        versionName = if (testAds) "1.1.0-test" else "1.1.0"
    }

    // Yükleme anahtarı: keystore.properties (git'e GİRMEZ). Yoksa sürüm derlemesi imzasız çıkar.
    val keystoreFile = rootProject.file("keystore.properties")
    val keystore = Properties().apply { if (keystoreFile.exists()) keystoreFile.inputStream().use(::load) }
    signingConfigs {
        if (keystoreFile.exists()) {
            create("release") {
                storeFile = rootProject.file(keystore.getProperty("storeFile"))
                storePassword = keystore.getProperty("storePassword")
                keyAlias = keystore.getProperty("keyAlias")
                keyPassword = keystore.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        debug {
            manifestPlaceholders["admobAppId"] = testAdmobAppId
            buildConfigField("String", "ADMOB_INTERSTITIAL_ID", "\"$testInterstitialId\"")
        }
        release {
            manifestPlaceholders["admobAppId"] = if (testAds) testAdmobAppId else admobAppId
            buildConfigField(
                "String", "ADMOB_INTERSTITIAL_ID",
                "\"${if (testAds) testInterstitialId else admobInterstitialId}\"",
            )
            // Kodu küçültür ve karıştırır (R8), kullanılmayan kaynakları atar.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfigs.findByName("release")?.let { signingConfig = it }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures { compose = true; buildConfig = true }
    testOptions { unitTests.isReturnDefaultValues = true }
}

kotlin {
    compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")
    implementation("androidx.compose.ui:ui-tooling-preview")
    debugImplementation("androidx.compose.ui:ui-tooling")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
    // 25.3.0 ve sonrası Kotlin 2.3 ile derlenmiş; projenin Kotlin'i (2.1) en çok 25.2.0'ı okuyabilir.
    // Kotlin'i 2.3'e yükseltince bu sürüm de yükseltilebilir.
    implementation("com.google.android.gms:play-services-ads:25.2.0")
    implementation("com.google.android.ump:user-messaging-platform:4.0.0")

    testImplementation("junit:junit:4.13.2")
}

// Gerçek yayın sürümü gerçek AdMob kimlikleri olmadan derlenmesin (yoksa reklam geliri olmaz).
tasks.matching { it.name == "preReleaseBuild" && !testAds }.configureEach {
    val appId = admobAppId
    val unitId = admobInterstitialId
    doFirst {
        val ok = Regex("""ca-app-pub-\d{16}~\d{10}""").matches(appId) &&
            Regex("""ca-app-pub-\d{16}/\d{10}""").matches(unitId) &&
            !appId.contains("3940256099942544") && !unitId.contains("3940256099942544")
        if (!ok) {
            throw GradleException(
                "AdMob kimlikleri eksik ya da hatalı. gradle.properties dosyasına admob.appId " +
                    "(ca-app-pub-...~...) ve admob.interstitialId (ca-app-pub-.../...) yaz. Bkz. PLAY_STORE.md",
            )
        }
    }
}
