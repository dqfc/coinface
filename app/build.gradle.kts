plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.coinface.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.coinface.app"
        minSdk = 24
        targetSdk = 35
        versionCode = 14
        versionName = "0.1.3"
    }

    // Set by the GitHub Actions build from repository secrets.
    val keystorePath = System.getenv("KEYSTORE_PATH")
    if (!keystorePath.isNullOrEmpty()) {
        signingConfigs {
            create("release") {
                storeFile = file(keystorePath)
                storeType = "PKCS12"
                storePassword = System.getenv("KEYSTORE_PASSWORD")
                keyAlias = "coinface"
                keyPassword = System.getenv("KEYSTORE_PASSWORD")
            }
        }
    }

    // The in-app privacy policy is the same file that GitHub shows.
    sourceSets["main"].assets.srcDir(layout.buildDirectory.dir("privacy"))

    buildTypes {
        release {
            signingConfig = signingConfigs.findByName("release")
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}

val copyPrivacyPolicy by tasks.registering(Copy::class) {
    from(rootProject.file("PRIVACY.md"))
    into(layout.buildDirectory.dir("privacy"))
}
tasks.named("preBuild") { dependsOn(copyPrivacyPolicy) }
