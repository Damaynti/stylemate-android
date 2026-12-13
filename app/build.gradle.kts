plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

android {
    namespace = "app.stylemate"

    // Версии SDK берутся из gradle/libs.versions.toml, а не пишутся числом здесь:
    // так Android Studio не предлагает «Use version catalog instead» и все версии
    // лежат в одном файле.
    compileSdk = libs.versions.compileSdk.get().toInt()

    defaultConfig {
        applicationId = "app.stylemate"
        minSdk = libs.versions.minSdk.get().toInt()
        // targetSdk намеренно на шаг ниже compileSdk: MVP проверен на API 35,
        // а свежий compileSdk нужен только для сборки. Подавляем подсказку IDE.
        //noinspection OldTargetApi
        targetSdk = libs.versions.targetSdk.get().toInt()
        versionCode = 1
        versionName = "1.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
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

// Настройки компилятора Kotlin — на уровне модуля, а не внутри android { }:
// в AGP 8.13 DSL android.kotlin {} помечен как устаревший и подсвечивается в IDE.
kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        // экспериментальные API Material3 (TopAppBar) и FlowRow разрешены явно
        freeCompilerArgs.addAll(
            "-opt-in=androidx.compose.material3.ExperimentalMaterial3Api",
            "-opt-in=androidx.compose.foundation.layout.ExperimentalLayoutApi"
        )
    }
}

ksp {
    // схема Room в JSON — удобно для отчёта и отладки миграций
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    // collectAsStateWithLifecycle() — собирает Flow только когда экран виден
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(libs.androidx.navigation.compose)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    implementation(libs.coil.compose)
    implementation(libs.kotlinx.coroutines.android)

    // Все версии — из version catalog, без строк прямо в этом файле
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}

/**
 * Результаты тестов печатаются в терминале — без открытия HTML-отчёта.
 *
 * Вывод как в IDE: имя класса → имя теста → PASSED/FAILED → время.
 * Отдельно печатается итог по классу, поэтому видно и общий счёт.
 * HTML-отчёт при этом никуда не девается: он лежит в build/reports/tests.
 */
tasks.withType<Test>().configureEach {
    testLogging {
        events("passed", "failed", "skipped")
        showStandardStreams = false
        showExceptions = true
        showCauses = true
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
        afterSuite(
            KotlinClosure2<TestDescriptor, TestResult, Unit>({ desc, result ->
                if (desc.parent == null) {
                    println(
                        "\n=== ${desc.displayName}: " +
                            "${result.testCount} тестов, " +
                            "успешно ${result.successfulTestCount}, " +
                            "провалено ${result.failedTestCount}, " +
                            "пропущено ${result.skippedTestCount} ==="
                    )
                }
            })
        )
    }
}
