import java.io.FileInputStream
import java.util.Properties
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

val keystorePropertiesFile = rootProject.file("keystore.properties")
val keystoreProperties = Properties()

if (keystorePropertiesFile.exists() && keystorePropertiesFile.isFile) {
    try {
        FileInputStream(keystorePropertiesFile).use { stream ->
            keystoreProperties.load(stream)
        }
    } catch (_: Exception) {
        // Fallback for file read errors
    }
}

val releaseStoreFilePath = keystoreProperties.getProperty("LUMO_UPLOAD_STORE_FILE")?.trim()?.removeSurrounding("\"")?.removeSurrounding("'")
val releaseStorePassword = keystoreProperties.getProperty("LUMO_UPLOAD_STORE_PASSWORD")?.trim()?.removeSurrounding("\"")?.removeSurrounding("'")
val releaseKeyAlias = keystoreProperties.getProperty("LUMO_UPLOAD_KEY_ALIAS")?.trim()?.removeSurrounding("\"")?.removeSurrounding("'")
val releaseKeyPassword = keystoreProperties.getProperty("LUMO_UPLOAD_KEY_PASSWORD")?.trim()?.removeSurrounding("\"")?.removeSurrounding("'")

val resolvedStoreFile = if (!releaseStoreFilePath.isNullOrBlank()) file(releaseStoreFilePath) else null
val hasValidStoreFile = resolvedStoreFile != null && resolvedStoreFile.exists()

val hasReleaseSigningConfig = hasValidStoreFile &&
        !releaseStorePassword.isNullOrBlank() &&
        !releaseKeyAlias.isNullOrBlank() &&
        !releaseKeyPassword.isNullOrBlank()

android {
    namespace = "com.tanmay.lumo"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.tanmay.lumo"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        buildConfigField(
            "String",
            "BASE_URL",
            "\"https://lumo-backend-omega.vercel.app/\""
        )
    }

    signingConfigs {
        create("release") {
            if (hasReleaseSigningConfig) {
                storeFile = resolvedStoreFile
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        getByName("release") {
            if (hasReleaseSigningConfig) {
                signingConfig = signingConfigs.getByName("release")
            }
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            isReturnDefaultValues = true
        }
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.androidx.junit)
    testImplementation("androidx.test:core-ktx:1.5.0")
    testImplementation(libs.robolectric)
    testImplementation("org.mockito:mockito-core:5.11.0")
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.scalars)
    implementation(libs.retrofit.converter.gson)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.socketio.client)
    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)
}

tasks.configureEach {
    if (name.contains("Release", ignoreCase = true) &&
        (name.startsWith("assemble") || name.startsWith("bundle") || name.startsWith("package") || name.startsWith("sign") || name.startsWith("validate"))
    ) {
        val isConfigured = hasReleaseSigningConfig
        val taskName = name
        val rootPath = layout.projectDirectory.asFile.parentFile?.absolutePath ?: ""
        val propFilePath = layout.projectDirectory.file("../keystore.properties").asFile.absolutePath

        val missingMsg = if (!hasValidStoreFile && !releaseStoreFilePath.isNullOrBlank()) {
            "Keystore file not found at '$releaseStoreFilePath'"
        } else if (!hasReleaseSigningConfig) {
            "keystore.properties file missing at '$propFilePath' or contains missing/blank credentials"
        } else ""

        doFirst {
            if (!isConfigured) {
                throw InvalidUserDataException(
                    "Release build task '$taskName' failed: Release signing is not properly configured ($missingMsg). " +
                            "Please create 'keystore.properties' in root project directory '$rootPath' with LUMO_UPLOAD_STORE_FILE, LUMO_UPLOAD_STORE_PASSWORD, LUMO_UPLOAD_KEY_ALIAS, and LUMO_UPLOAD_KEY_PASSWORD."
                )
            }
        }
    }
}

tasks.withType<Test>().configureEach {
    jvmArgs("-Dnet.bytebuddy.experimental=true")
}

tasks.withType<KotlinCompile>().configureEach {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_11)
    }
}
