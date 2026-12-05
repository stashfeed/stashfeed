import java.util.Base64
import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
    id("com.google.dagger.hilt.android")
    id("io.github.takahirom.roborazzi")
    id("com.apollographql.apollo")
    id("org.jetbrains.kotlin.plugin.serialization")
}

// Release signing secrets live outside the repo: ~/.stashfeed/keystore.properties (or the file named by
// STASHFEED_KEYSTORE_PROPERTIES). Entries in local.properties win over it.
val localProperties = Properties().apply {
    val signingFile = providers.environmentVariable("STASHFEED_KEYSTORE_PROPERTIES").orNull
        ?.let(::File)
        ?: File(System.getProperty("user.home"), ".stashfeed/keystore.properties")
    listOf(signingFile, rootProject.file("local.properties"))
        .filter { it.isFile }
        .forEach { file -> file.inputStream().use(::load) }
}

fun localProperty(vararg names: String): String? = names.asSequence()
    .mapNotNull { name -> localProperties.getProperty(name)?.trim()?.takeIf { it.isNotBlank() } }
    .firstOrNull()

fun environmentVariable(name: String): String? = providers.environmentVariable(name).orNull
    ?.trim()
    ?.takeIf { it.isNotBlank() }

val releaseSigningKeystoreBase64 = environmentVariable("ANDROID_SIGNING_KEYSTORE_BASE64")
val releaseSigningStorePassword = environmentVariable("ANDROID_SIGNING_STORE_PASSWORD")
    ?: localProperty("ANDROID_SIGNING_STORE_PASSWORD", "android.signing.storePassword", "storePassword")
val releaseSigningKeyAlias = environmentVariable("ANDROID_SIGNING_KEY_ALIAS")
    ?: localProperty("ANDROID_SIGNING_KEY_ALIAS", "android.signing.keyAlias", "keyAlias")
val releaseSigningKeyPassword = environmentVariable("ANDROID_SIGNING_KEY_PASSWORD")
    ?: localProperty("ANDROID_SIGNING_KEY_PASSWORD", "android.signing.keyPassword", "keyPassword")
val localReleaseSigningKeystoreFile = localProperty("ANDROID_SIGNING_KEYSTORE_FILE", "android.signing.storeFile", "storeFile")
    ?.let { rootProject.file(it) }
    ?: rootProject.file("stashfeed-release.jks")
val generatedReleaseSigningKeystoreFile = layout.buildDirectory.file("signing/release-keystore.jks").get().asFile
val releaseSigningKeystoreFile = if (releaseSigningKeystoreBase64 != null) {
    generatedReleaseSigningKeystoreFile
} else {
    localReleaseSigningKeystoreFile
}
val hasReleaseSigningKeystore = releaseSigningKeystoreBase64 != null || localReleaseSigningKeystoreFile.isFile
val hasReleaseSigningConfig = hasReleaseSigningKeystore &&
    listOf(
        releaseSigningStorePassword,
        releaseSigningKeyAlias,
        releaseSigningKeyPassword,
    ).all { !it.isNullOrBlank() }

if (releaseSigningKeystoreBase64 != null) {
    generatedReleaseSigningKeystoreFile.parentFile.mkdirs()
    generatedReleaseSigningKeystoreFile.writeBytes(Base64.getDecoder().decode(releaseSigningKeystoreBase64))
}

android {
    testOptions {
        // Robolectric screenshot tests need the app's resources (strings, themes).
        unitTests.isIncludeAndroidResources = true
    }
    namespace = "gomeng.dev.stashplayer"
    compileSdk = 36

    defaultConfig {
        applicationId = "app.stashfeed"
        minSdk = 29
        targetSdk = 36
        versionCode = 22
        versionName = "2.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables.useSupportLibrary = true
    }

    signingConfigs {
        if (hasReleaseSigningConfig) {
            create("release") {
                storeFile = releaseSigningKeystoreFile
                storePassword = releaseSigningStorePassword
                keyAlias = releaseSigningKeyAlias
                keyPassword = releaseSigningKeyPassword
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }

        release {
            // Without release keys (local builds) sign with the debug key so the optimized build can be
            // installed for testing; CI provides the real keys through the environment.
            signingConfig = if (hasReleaseSigningConfig) {
                signingConfigs.getByName("release")
            } else {
                signingConfigs.getByName("debug")
            }
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }

        // Release-optimized (not debuggable) but installs over the debug app, for measuring smoothness.
        create("benchmark") {
            initWith(getByName("release"))
            signingConfig = signingConfigs.getByName("debug")
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-benchmark"
            matchingFallbacks += listOf("release")
            isDebuggable = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

// Typed GraphQL: operations in src/main/graphql/stash are checked against the Stash schema at build time.
apollo {
    service("stash") {
        packageName.set("gomeng.dev.stashplayer.graphql")
        srcDir("src/main/graphql/stash")
        mapScalar("Int64", "kotlin.Long", "com.apollographql.apollo.api.LongAdapter")
        mapScalarToKotlinString("Time")
        mapScalarToKotlinString("Timestamp")
        mapScalar("Map", "kotlin.Any", "com.apollographql.apollo.api.AnyAdapter")
        mapScalar("Any", "kotlin.Any", "com.apollographql.apollo.api.AnyAdapter")
        mapScalar("BoolMap", "kotlin.Any", "com.apollographql.apollo.api.AnyAdapter")
        mapScalar("PluginConfigMap", "kotlin.Any", "com.apollographql.apollo.api.AnyAdapter")
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2026.02.00")

    implementation(composeBom)
    androidTestImplementation(composeBom)

    implementation("androidx.core:core-ktx:1.17.0")
    // Installs the baseline profile (src/main/baseline-prof.txt) on sideloaded APKs too.
    implementation("androidx.profileinstaller:profileinstaller:1.3.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.10.0")
    implementation("androidx.activity:activity-compose:1.12.0")
    implementation("androidx.core:core-splashscreen:1.0.1")
    implementation("androidx.biometric:biometric:1.1.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.graphics:graphics-shapes:1.1.0")
    // Navigation 3: the back stack is plain state the app owns (app/navigation/StashNavigation.kt).
    implementation("androidx.navigation3:navigation3-runtime:1.1.0")
    implementation("androidx.navigation3:navigation3-ui:1.1.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-navigation3:2.10.0")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-core:1.9.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.10.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.10.0")
    implementation("androidx.compose.material:material-icons-extended")

    implementation("androidx.media3:media3-exoplayer:1.9.0")
    implementation("androidx.media3:media3-exoplayer-hls:1.9.0")
    implementation("androidx.media3:media3-exoplayer-dash:1.9.0")
    implementation("androidx.media3:media3-ui:1.9.0")
    implementation("androidx.media3:media3-session:1.9.0")

    implementation("io.coil-kt.coil3:coil-compose:3.3.0")
    implementation("io.coil-kt.coil3:coil-network-okhttp:3.3.0")
    implementation("io.coil-kt.coil3:coil-gif:3.3.0")

    implementation("androidx.room:room-runtime:2.8.4")
    implementation("androidx.room:room-ktx:2.8.4")
    ksp("androidx.room:room-compiler:2.8.4")
    implementation("com.google.dagger:hilt-android:2.57.1")
    ksp("com.google.dagger:hilt-compiler:2.57.1")
    implementation("androidx.hilt:hilt-lifecycle-viewmodel-compose:1.3.0")

    implementation("androidx.datastore:datastore-preferences:1.1.7")

    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.apollographql.apollo:apollo-api:5.2.0")
    implementation("com.squareup.okhttp3:okhttp:5.1.0")
    implementation("com.squareup.okhttp3:logging-interceptor:5.1.0")
    implementation("com.squareup.retrofit2:converter-moshi:2.11.0")
    implementation("com.squareup.moshi:moshi-kotlin:1.15.1")

    testImplementation("junit:junit:4.13.2")
    // Screenshot tests (Robolectric renders Compose on the JVM, Roborazzi compares the images).
    testImplementation("org.robolectric:robolectric:4.16")
    testImplementation("io.github.takahirom.roborazzi:roborazzi:1.43.0")
    testImplementation("io.github.takahirom.roborazzi:roborazzi-compose:1.43.0")
    testImplementation("io.github.takahirom.roborazzi:roborazzi-junit-rule:1.43.0")
    testImplementation(composeBom)
    testImplementation("androidx.compose.ui:ui-test-junit4")
    testImplementation("org.json:json:20240303")
    testImplementation("com.apollographql.apollo:apollo-ast:5.2.0")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.6.1")
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}
