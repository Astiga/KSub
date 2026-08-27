import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.compose.compiler)
}

// Bundle the repo-root NOTICE into the APK's assets. MIT requires the upstream copyright and
// permission notice to travel with every copy of the software, and a shipped APK is a copy.
// Copied rather than duplicated so the root file stays the single source of truth.
val bundleNotice by tasks.registering(Copy::class) {
    from(rootProject.file("NOTICE"))
    into(layout.buildDirectory.dir("generated/notice"))
}

android {
    namespace = "fm.ksub.android"
    compileSdk = 35
    defaultConfig {
        applicationId = "fm.ksub.android"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.14"
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
    buildTypes {
        getByName("debug") {
            isMinifyEnabled = false
            isDebuggable = true
            isJniDebuggable = false
            isShrinkResources = false
            isPseudoLocalesEnabled = false
            buildConfigField("boolean", "COMPOSE_DEBUG", "true")
        }
        getByName("release") {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("debug")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }
    sourceSets.getByName("main") {
        assets.srcDir(layout.buildDirectory.dir("generated/notice"))
    }
}

// An assets srcDir carries no task dependency of its own, so mergeAssets has nothing telling it to
// wait for bundleNotice. Without this the file is silently absent from a clean-built APK — it only
// appears on a second build, once the copy happens to have run already.
tasks.matching { it.name.startsWith("merge") && it.name.endsWith("Assets") }
    .configureEach { dependsOn(bundleNotice) }

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_1_8)
    }
}

dependencies {
    implementation(project(":shared"))
    implementation(libs.androidx.activity.compose)
    implementation(libs.koin.android)
}
