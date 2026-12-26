plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "dev.jvqtil.neva"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "dev.jvqtil.neva"
        minSdk = 24
        targetSdk = 37
        versionCode = 130
        versionName = "2.0.0-slop-max"
    }

    signingConfigs {
        create("release") {
            storeFile = (
                    providers.gradleProperty("NEVA_KEYSTORE").orNull
                        ?: System.getenv("NEVA_KEYSTORE")
                    )?.let { rootProject.file(it) }

            storePassword =
                providers.gradleProperty("NEVA_KEYSTORE_PASSWORD").orNull
                    ?: System.getenv("NEVA_KEYSTORE_PASSWORD")

            keyAlias =
                providers.gradleProperty("NEVA_KEY_ALIAS").orNull
                    ?: System.getenv("NEVA_KEY_ALIAS")

            keyPassword =
                providers.gradleProperty("NEVA_KEY_PASSWORD").orNull
                    ?: System.getenv("NEVA_KEY_PASSWORD")
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".blaze"
            versionNameSuffix = "-blaze"
        }

        release {
            signingConfig = signingConfigs.getByName("release")

            optimization {
                enable = true
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity)
    implementation(libs.androidx.webkit)
    implementation(libs.material)
}