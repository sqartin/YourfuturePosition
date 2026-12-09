import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.Properties

// Reklam kimlikleri. Test sürümü her zaman Google'ın deneme reklamlarını kullanır (kendi gerçek
// reklamına tıklamak AdMob hesabını kapattırabilir). Gerçek yayın sürümü gradle.properties
// içindeki admob.* değerlerini kullanır; boşsa derleme durur.
val testAdmobAppId = "ca-app-pub-3940256099942544~3347511713"
val testInterstitialId = "ca-app-pub-3940256099942544/1033173712"
val testRewardedId = "ca-app-pub-3940256099942544/5224354917"
val admobAppId = providers.gradleProperty("admob.appId").orNull?.trim().orEmpty()
val admobInterstitialId = providers.gradleProperty("admob.interstitialId").orNull?.trim().orEmpty()
val admobRewardedId = providers.gradleProperty("admob.rewardedId").orNull?.trim().orEmpty()

// Test reklamlı yayın sürümü: ./gradlew :app:bundleRelease -PtestAds=true
val testAds = providers.gradleProperty("testAds").orNull == "true"

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.rapstargaming.game"
    compileSdk = 36

    defaultConfig {
        // Play Console'daki paket adı; yayından sonra değiştirilemez.
        applicationId = "com.rapstargaming.game"
        minSdk = 26
        targetSdk = 36
        // Test sürümünün numarası gerçek sürümden bir eksiktir (önce test, sonra gerçek sürüm
        // yüklenebilsin). Yeni sürümde releaseCode'u 2 artır.
        val releaseCode = 2
        versionCode = if (testAds) releaseCode - 1 else releaseCode
        versionName = if (testAds) "1.0.0-test" else "1.0.0"
    }

    // Yükleme anahtarı: keystore.properties (git'e GİRMEZ). Yoksa yayın sürümü imzasız çıkar.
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
            buildConfigField("String", "ADMOB_REWARDED_ID", "\"$testRewardedId\"")
            buildConfigField("boolean", "TEST_ADS", "true")
        }
        release {
            manifestPlaceholders["admobAppId"] = if (testAds) testAdmobAppId else admobAppId
            buildConfigField(
                "String", "ADMOB_INTERSTITIAL_ID",
                "\"${if (testAds) testInterstitialId else admobInterstitialId}\"",
            )
            buildConfigField(
                "String", "ADMOB_REWARDED_ID",
                "\"${if (testAds) testRewardedId else admobRewardedId}\"",
            )
            buildConfigField("boolean", "TEST_ADS", testAds.toString())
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
    buildFeatures { buildConfig = true }
}

kotlin {
    compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-ktx:1.9.3")
    implementation("androidx.webkit:webkit:1.12.1")
    // 25.3.0 ve sonrası Kotlin 2.3 ile derlenmiş; projenin Kotlin'i (2.1) en çok 25.2.0'ı okuyabilir.
    implementation("com.google.android.gms:play-services-ads:25.2.0")
    implementation("com.google.android.ump:user-messaging-platform:4.0.0")
}

// ---- Oyun (web) paketi ----
// Oyunun kendisi ../web klasöründe TypeScript ile yazılıdır ve tek bir index.html olarak derlenir.
// Bu görevler onu derleyip uygulamanın assets/www klasörüne koyar; ayrıca bir şey yapmaya gerek yok.
// Node kurulu değilse ve dist hazırsa: -PskipWebBuild
val webDir = rootProject.file("../web")
val generatedWebAssets = layout.buildDirectory.dir("generated/webAssets")

val buildWeb by tasks.registering(Exec::class) {
    description = "Oyunun web paketini derler (npm run build)."
    workingDir = webDir
    val npm = if (System.getProperty("os.name").lowercase().contains("windows")) "npm.cmd" else "npm"
    commandLine(npm, "run", "build")
    inputs.dir(File(webDir, "src"))
    inputs.files(
        File(webDir, "index.html"), File(webDir, "package.json"), File(webDir, "package-lock.json"),
        File(webDir, "vite.config.ts"), File(webDir, "tsconfig.json"),
    )
    outputs.dir(File(webDir, "dist"))
    val skip = providers.gradleProperty("skipWebBuild").isPresent
    onlyIf { !skip }
}

val syncWebAssets by tasks.registering(Sync::class) {
    description = "Derlenen oyunu assets/www altına kopyalar."
    dependsOn(buildWeb)
    from(File(webDir, "dist"))
    into(generatedWebAssets.map { it.dir("www") })
}

android.sourceSets.getByName("main").assets.srcDir(generatedWebAssets)
tasks.named("preBuild") { dependsOn(syncWebAssets) }

// Gerçek yayın sürümü gerçek AdMob kimlikleri olmadan derlenmesin (yoksa reklam geliri olmaz).
tasks.matching { it.name == "preReleaseBuild" && !testAds }.configureEach {
    val appId = admobAppId
    val interstitialId = admobInterstitialId
    val rewardedId = admobRewardedId
    doFirst {
        val unit = Regex("""ca-app-pub-\d{16}/\d{10}""")
        val ok = Regex("""ca-app-pub-\d{16}~\d{10}""").matches(appId) &&
            unit.matches(interstitialId) && unit.matches(rewardedId) &&
            listOf(appId, interstitialId, rewardedId).none { it.contains("3940256099942544") }
        if (!ok) {
            throw GradleException(
                "AdMob kimlikleri eksik ya da hatalı. gradle.properties dosyasına admob.appId " +
                    "(ca-app-pub-...~...), admob.rewardedId ve admob.interstitialId (ca-app-pub-.../...) yaz; " +
                    "ya da test reklamlı sürüm için -PtestAds=true kullan.",
            )
        }
    }
}
