plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.enigma.aminlivetv"
    compileSdk = 35
    buildToolsVersion = "35.0.0"
    // Opt-in signed instrumentation for an original-app upgrade on a disposable emulator.
    testBuildType = if (providers.gradleProperty("productionUpgradeTest").orNull == "true") "release" else "debug"

    defaultConfig {
        applicationId = "com.enigma.aminlivetv"
        minSdk = 26
        targetSdk = 35
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        versionCode = 22
        versionName = "3.13.0"
        buildConfigField(
            "String", "CATALOG_URL",
            "\"https://raw.githubusercontent.com/Skyspiriit/Amin-Live-TV/main/channels.json\""
        )
        buildConfigField("boolean", "TEST_CATALOG", "false")
    }

    val keyPath = System.getenv("AMIN_LIVE_TV_KEYSTORE")
    if (keyPath != null) {
        signingConfigs.create("aminLiveTv") {
            storeFile = file(keyPath)
            storePassword = System.getenv("AMIN_LIVE_TV_STORE_PASSWORD")
            keyPassword = System.getenv("AMIN_LIVE_TV_KEY_PASSWORD")
            keyAlias = System.getenv("AMIN_LIVE_TV_KEY_ALIAS")
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".captions.qa"
            versionNameSuffix = "-captions-preview"
            resValue("string", "app_name", "Amin TV Captions Preview")
            manifestPlaceholders["networkPolicy"] = "@xml/network_security_qa"
            providers.gradleProperty("testCatalogUrl").orNull?.let { url ->
                require(url.matches(Regex("http://127\\.0\\.0\\.1:[0-9]+/[a-zA-Z0-9/._-]+")))
                versionNameSuffix = ""
                buildConfigField("String", "CATALOG_URL", "\"$url\"")
                buildConfigField("boolean", "TEST_CATALOG", "true")
                manifestPlaceholders["networkPolicy"] = "@xml/network_security_qa"
            }
        }
        release {
            if (keyPath != null) signingConfig = signingConfigs.getByName("aminLiveTv")
        }
    }

    defaultConfig.manifestPlaceholders["networkPolicy"] = "@xml/network_security"

    buildFeatures {
        buildConfig = true
    }

    sourceSets.named("main") {
        assets.srcDir(rootProject.layout.buildDirectory.dir("generated/catalogue"))
    }
    if (providers.gradleProperty("productionUpgradeTest").orNull == "true") {
        sourceSets.named("androidTest") {
            java.setSrcDirs(listOf("src/productionUpgradeTest/java"))
            assets.setSrcDirs(emptyList<String>())
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlin.jvmToolchain(17)
}

if (providers.gradleProperty("productionUpgradeTest").orNull == "true") {
    kotlin.sourceSets.named("androidTest") {
        kotlin.setSrcDirs(listOf("src/productionUpgradeTest/java"))
    }
}

val bundleCatalogue by tasks.registering(Copy::class) {
    from(rootProject.file("channels.json"))
    into(rootProject.layout.buildDirectory.dir("generated/catalogue"))
}
tasks.named("preBuild").configure { dependsOn(bundleCatalogue) }

tasks.withType<org.gradle.api.tasks.testing.Test>().configureEach {
    inputs.file(rootProject.file("channels.json"))
    inputs.file(rootProject.file("docs/p1a/catalogue-proposal.patch.json"))
}

dependencies {
    val media3 = "1.8.0"
    implementation("androidx.media3:media3-exoplayer:$media3")
    implementation("androidx.media3:media3-exoplayer-hls:$media3")
    implementation("androidx.media3:media3-exoplayer-dash:$media3")
    implementation("androidx.media3:media3-ui:$media3")
    androidTestImplementation("androidx.test:core:1.7.0")
    androidTestImplementation("androidx.test:runner:1.7.0")
    androidTestImplementation("androidx.test.ext:junit:1.3.0")
    testImplementation("junit:junit:4.13.2")
    // Real org.json for catalogue parsing tests; Android's copy is only a stub on the JVM.
    testImplementation("org.json:json:20240303")
}
