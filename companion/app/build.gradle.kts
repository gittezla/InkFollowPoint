plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "org.inkfollowpoint.companion"
    compileSdk = 35

    defaultConfig {
        applicationId = "org.inkfollowpoint.companion"
        minSdk = 31
        targetSdk = 35
        versionCode = 8
        versionName = "0.5.1"
        // Where the source lives. Set by the build (CI passes its own repository), so the address is in the app but
        // not in the source; empty hides the link.
        resValue("string", "project_url", System.getenv("IFP_PROJECT_URL") ?: "")
    }

    // CI keeps one debug key between runs so that builds update in place; see .github/workflows/companion.yml.
    // Without the variable the usual local debug key is used. The values are Android's public debug defaults.
    signingConfigs {
        getByName("debug") {
            System.getenv("IFP_DEBUG_KEYSTORE")?.let { path ->
                storeFile = file(path)
                storePassword = "android"
                keyAlias = "androiddebugkey"
                keyPassword = "android"
            }
        }
        // The release key never enters the repository. The release workflow writes it from the repository's
        // secrets to a temporary file and passes its path and password; see docs/development.md#releases.
        create("release") {
            System.getenv("IFP_RELEASE_KEYSTORE")?.let { path ->
                storeFile = file(path)
                storeType = "pkcs12"
                storePassword = System.getenv("IFP_RELEASE_PASSWORD")
                keyAlias = "inkfollowpoint"
                keyPassword = System.getenv("IFP_RELEASE_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            // Without the key, a release build stays unsigned and cannot be installed.
            if (System.getenv("IFP_RELEASE_KEYSTORE") != null) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    lint {
        abortOnError = true
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.media3:media3-session:1.5.1")
    testImplementation("junit:junit:4.13.2")
}
