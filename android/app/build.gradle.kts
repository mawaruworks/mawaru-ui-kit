import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "works.mawaru.uikit"
    compileSdk = 36

    defaultConfig {
        applicationId = "works.mawaru.uikit"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
    }

    // 見本アプリ用の固定デバッグ署名。CI がビルドのたびに別の鍵を作ると、
    // 端末で上書き更新できず毎回アンインストールが必要になるため、鍵をリポジトリに置く（公開用ではない）
    signingConfigs {
        getByName("debug") {
            storeFile = file("debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("debug")
        }
        release {
            isMinifyEnabled = false
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
    }
    // アプリごとの言語（Android 13+ の 設定 → アプリ → 言語）に、values-ja などから選べる言語の一覧を自動で出す
    androidResources {
        generateLocaleConfig = true
    }
    // 画面を描いて色を調べる検査（Robolectric）で、リソースとフォントを読めるようにする
    testOptions {
        unitTests.isIncludeAndroidResources = true
        unitTests.all { it.testLogging.showStandardStreams = true }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    // キットの部品（containers/・theme/）。見本アプリはこれを使って画面を組む
    implementation(project(":mawaru-ui"))
    val composeBom = platform("androidx.compose:compose-bom:2025.10.00")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    // Material 3 Expressive（MotionScheme.expressive など）を使うため 1.4 系を明示
    implementation("androidx.compose.material3:material3:1.4.0")
    implementation("androidx.activity:activity-compose:1.11.0")
    implementation("androidx.navigation:navigation-compose:2.9.5")
    implementation("androidx.core:core-ktx:1.17.0")
    implementation("androidx.window:window:1.4.0")
    debugImplementation("androidx.compose.ui:ui-tooling")

    // 色の検査（app/src/test/.../ContrastTest.kt）
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.18.1")
    testImplementation(composeBom)
    testImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
