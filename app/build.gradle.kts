plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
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
        versionCode = 1
        versionName = "1.0"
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
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.core.ktx)
    implementation(libs.material)
    implementation(libs.androidx.runtime)
    implementation(platform(libs.androidx.compose.bom))

    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.core)

    implementation(libs.androidx.sqlite.framework)
    implementation(libs.androidx.room3.runtime)
    ksp(libs.androidx.room3.compiler)
}

composeCompiler {
    includeComposeMappingFile.set(false)
}