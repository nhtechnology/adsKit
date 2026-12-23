plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.plugin.compose")
    id("maven-publish")


}

android {
    namespace = "io.monetize.kit.sdk"
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        minSdk = 24

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        consumerProguardFiles("consumer-rules.pro")
    }

    publishing {
        singleVariant("release") {
            withSourcesJar()
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }


    buildFeatures{
        compose = true
        buildConfig = true
    }
}

// Library version for the license check report; read from `version` below, so it follows each release bump
androidComponents {
    onVariants { variant ->
        variant.buildConfigFields?.put(
            "LIBRARY_VERSION",
            com.android.build.api.variant.BuildConfigField("String", "\"${project.version}\"", null)
        )
    }
}

group = "com.github.nhtechnology"
version = "4.0.17.1-rc-adapter"


afterEvaluate {
    publishing {
        publications {
            create<MavenPublication>("release") {
                from(components["release"])
                groupId = "com.github.nhtechnology"
                artifactId = "MonetizeKit"
                version = "4.0.17.1-rc-adapter"
            }
        }
    }
}

dependencies {
    //noinspection UseTomlInstead
    implementation("androidx.core:core-ktx:1.19.1")
    implementation("androidx.appcompat:appcompat:1.8.0")
    implementation("com.google.android.material:material:1.14.0")
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation(platform("androidx.compose:compose-bom:2026.12.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")


    implementation("com.google.android.gms:play-services-ads:25.5.0")
    implementation("com.google.android.play:hsdp:2.2.0")
    implementation("com.intuit.sdp:sdp-android:1.1.1")
    implementation("com.intuit.ssp:ssp-android:1.1.1")

    implementation("com.google.android.play:app-update-ktx:2.1.0")
    implementation("network.chaintech:sdp-ssp-compose-multiplatform:1.0.7")


    val lifecycle = "2.11.1"
    implementation("androidx.lifecycle:lifecycle-livedata-ktx:$lifecycle")
    implementation("androidx.lifecycle:lifecycle-process:$lifecycle")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:$lifecycle")


    implementation(platform("com.google.firebase:firebase-bom:34.19.0"))
    implementation("com.google.firebase:firebase-messaging")
    implementation("com.google.firebase:firebase-analytics")
    implementation("com.google.firebase:firebase-crashlytics")
    implementation("com.google.firebase:firebase-config")
    implementation("com.google.firebase:firebase-perf")

    implementation("com.android.billingclient:billing-ktx:9.2.1")
    implementation("com.revenuecat.purchases:purchases:10.23.4")
    implementation("com.google.android.play:review-ktx:2.0.2")

    implementation("com.appsflyer:af-android-sdk:7.0.0")
    implementation("com.android.installreferrer:installreferrer:2.2")


    // mediation: meta, inmobi, liftoff(vungle), mintegral, pangle
    implementation("com.google.ads.mediation:inmobi:11.6.0.0")
    implementation("com.google.ads.mediation:vungle:7.8.1.0")
    implementation("com.google.ads.mediation:facebook:6.22.1.0")
    implementation("com.google.ads.mediation:mintegral:17.2.21.0")
    implementation("com.google.ads.mediation:pangle:8.4.0.6.0")
    implementation("com.google.ads.mediation:bigo:6.2.0.2")
    implementation("com.google.ads.mediation:fyber:8.5.1.0")

    configurations.configureEach {
        exclude(group = "com.google.android.libraries.ads.mobile.sdk", module = "ads-mobile-sdk")
    }

}