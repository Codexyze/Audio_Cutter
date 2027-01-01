
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    kotlin("plugin.serialization") version "2.4.10"
    alias(libs.plugins.google.gms.google.services)
    alias(libs.plugins.google.firebase.crashlytics)
    alias(libs.plugins.google.firebase.firebase.perf)
}

//These are test IDs only if app fails
val admobAppId: String = project.findProperty("ADMOB_APP_ID") as? String
    ?:"ca-app-pub-3940256099942544~3347511713"

val interstitialAdId: String = project.findProperty("INTERSTITIAL_AD_ID") as? String
    ?:"ca-app-pub-3940256099942544/1033173712"

val rewardedAdId: String = project.findProperty("REWARDED_AD_ID") as? String
    ?:"ca-app-pub-3940256099942544/5224354917"

val feedBackAds: String = project.findProperty("FEEDBACK_EMAIL") as? String ?:"your@email.com"

//test banner ad id
val bannerAdsID: String = project.findProperty("BANNER_ADS_ID")as? String ?:"ca-app-pub-3940256099942544/6300978111"

//revenue cat Test api key
val revenueCatApiKey: String = project.findProperty("REVENUE_CAT_API_KEY") as? String?:"replace-with-api-key"



android {
    namespace = "com.nutrino.audiocutter"
    compileSdk = 37
    compileSdkExtension = 1

    defaultConfig {
        manifestPlaceholders["ADMOB_APP_ID"] = admobAppId
        buildConfigField("String", "ADMOB_APP_ID", "\"$admobAppId\"")
        buildConfigField("String", "INTERSTITIAL_AD_ID", "\"$interstitialAdId\"")
        buildConfigField("String", "REWARDED_AD_ID", "\"$rewardedAdId\"")
        buildConfigField("String","FEEDBACK_EMAIL","\"$feedBackAds\"")
        buildConfigField("String","BANNER_ADS_ID","\"$bannerAdsID\"")
        buildConfigField("String","REVENUE_CAT_API_KEY","\"$revenueCatApiKey\"")
        applicationId = "com.nutrino.audiocutter"
        minSdk = 24
        targetSdk = 37
        versionCode = 43
        //2.0.1 (homescreen updated ) major ui update
        //2.0.2 (pro screen better packages , volume booster 500
        //2.1.2 complete ui update
        //2.1.1 ads bug fixed
        //2.2.1 added video filter
        //dependency updated
        // updated cancel subscription
        versionName = "2.2.3"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"


    }

    buildTypes {
        buildFeatures.buildConfig = true
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}
//rmove later
tasks.matching { it.name.contains("AarMetadata") }.configureEach {
    enabled = false
}

tasks.withType(org.jetbrains.kotlin.gradle.tasks.KotlinCompile::class.java).configureEach {
    compilerOptions {
        freeCompilerArgs.add("-Xskip-metadata-version-check")
        freeCompilerArgs.add("-Xmetadata-version=2.4.0")
    }
}

dependencies {

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.firebase.analytics)
    implementation(libs.firebase.crashlytics)
    implementation(libs.firebase.messaging)
    implementation(libs.firebase.perf)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)

    //  implementation("androidx.navigation:navigation-compose:$nav_version")
    implementation(libs.androidx.navigation)

    // Media3
    implementation ("androidx.media3:media3-transformer:1.11.1")
    implementation ("androidx.media3:media3-exoplayer:1.11.1")
    implementation ("androidx.media3:media3-ui:1.11.1")
    implementation ("androidx.media3:media3-common:1.11.1")
    implementation ("androidx.media3:media3-session:1.11.1")
    implementation("androidx.media3:media3-effect:1.11.1")

    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.13.0")

    implementation("com.google.dagger:hilt-android:2.61")
    ksp("com.google.dagger:hilt-android-compiler:2.61")
    implementation("androidx.hilt:hilt-navigation-compose:1.2.0")
    implementation("androidx.compose.material:material-icons-extended:1.7.8")
    implementation("androidx.core:core-splashscreen:1.2.0")
    //ads
    implementation("com.google.android.gms:play-services-ads:25.5.0")

    //Room
    val room_version = "2.8.5"
    implementation("androidx.room:room-runtime:$room_version")
    ksp("androidx.room:room-compiler:$room_version") // Use ksp for Kotlin.
    implementation("androidx.room:room-ktx:$room_version")

    //RevenueCat
    implementation("com.revenuecat.purchases:purchases:11.9.0")

    //DataPrefStore
    implementation("androidx.datastore:datastore-preferences:1.3.0")

}

