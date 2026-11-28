/*
 * まわるUIキットの部品（containers/・theme/・フォント・部品の文言）だけのライブラリ。
 * 見本アプリ（app/）も、キットを使うアプリ（Nook など）も、これを参照する。
 *
 * ほかのアプリのビルドに組み込まれたときは、そのアプリの Android Gradle プラグイン（AGP）と Kotlin の版で動く。
 * AGP 9 は Kotlin を内蔵しているので、Kotlin のプラグインを足すのは AGP 8（このキット単体のビルド）のときだけ。
 */
plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.plugin.compose")
}

val agpMajor = com.android.Version.ANDROID_GRADLE_PLUGIN_VERSION.substringBefore('.').toInt()
if (agpMajor < 9) apply(plugin = "org.jetbrains.kotlin.android")

android {
    namespace = "works.mawaru.ui"
    compileSdk = 36

    defaultConfig {
        minSdk = 26
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
    }
}

tasks.withType(org.jetbrains.kotlin.gradle.tasks.KotlinJvmCompile::class.java).configureEach {
    compilerOptions.jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2025.10.00")
    api(composeBom)
    api("androidx.compose.ui:ui")
    api("androidx.compose.foundation:foundation")
    // Material 3 Expressive（MotionScheme.expressive など）を使うため 1.4 系以上
    api("androidx.compose.material3:material3:1.4.0")
    implementation("androidx.activity:activity-compose:1.11.0")
    implementation("androidx.core:core-ktx:1.17.0")
    // 折りたたみの折れ目と折れ方（テーブルトップ・ブック）を読む（containers/Adaptive.kt）
    implementation("androidx.window:window:1.4.0")
}
