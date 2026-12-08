import com.android.build.api.variant.BuildConfigField

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    id("com.google.gms.google-services")
    id("com.google.firebase.crashlytics")
    alias(libs.plugins.hilt)
    alias(libs.plugins.ksp)
    jacoco
}

val coverageExcludes = listOf(
    "**/ui/components/**",
    "**/ui/*/components/**",
    "**/ui/profile/savedvocab/components/**",
    "**/ui/theme/**",
    "**/*ScreenKt*",
    "**/*RouteKt*",
    "**/*ComposableSingletons*",
    "**/app/**",
    "**/di/**",
    "**/MainActivity*",
    "**/Hilt_*",
    "**/*_Factory*",
    "**/*_HiltModules*",
    "**/*_MembersInjector*",
    "**/*_GeneratedInjector*",
    "**/Dagger*",
    "dagger/**",
    "hilt_aggregated_deps/**",
    "**/BuildConfig*",
    "**/R.class",
    "**/R$*.class"
)

val geminiKeyName = "GEMINI_API_KEY"
val geminiKeysName = "GEMINI_API_KEYS"

fun resolveConfigValue(name: String): String {
    val envFile = rootProject.file(".env")
    if (envFile.exists()) {
        val assignment = Regex("""^\s*(?:export\s+)?${Regex.escape(name)}\s*=\s*(?:"([^"]*)"|'([^']*)'|([^#\s]*))\s*(?:#.*)?$""")
        envFile.readLines().forEach { line ->
            assignment.matchEntire(line.trim())?.destructured?.let { (dq, sq, uq) ->
                val value = dq.ifEmpty { sq }.ifEmpty { uq }.trim()
                if (value.isNotEmpty()) return value
            }
        }
    }
    val localPropFile = rootProject.file("local.properties")
    if (localPropFile.exists()) {
        localPropFile.readLines().forEach { line ->
            if (line.trim().startsWith("$name=")) {
                val value = line.substringAfter("$name=").trim().trim('"', '\'')
                if (value.isNotEmpty()) return value
            }
        }
    }
    return System.getenv(name)?.trim().orEmpty()
}

fun escapeBuildConfigString(value: String): String =
    value.replace("\\", "\\\\").replace("\"", "\\\"")

android {
    namespace = "com.project.speakmate"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.project.speakmate"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        val resolvedKey = escapeBuildConfigString(resolveConfigValue(geminiKeyName))
        val resolvedKeys = escapeBuildConfigString(resolveConfigValue(geminiKeysName))
        buildConfigField("String", geminiKeyName, "\"$resolvedKey\"")
        buildConfigField("String", geminiKeysName, "\"$resolvedKeys\"")
    }

    buildTypes {
        debug {
            enableUnitTestCoverage = true
        }
        release {
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

tasks.register<JacocoReport>("jacocoCoreCoverageReport") {
    group = "verification"
    description = "Line coverage of core modules, excluding Compose UI and generated code."
    dependsOn("testDebugUnitTest")

    val buildDirectory = layout.buildDirectory
    executionData.setFrom(
        buildDirectory.file("outputs/unit_test_code_coverage/debugUnitTest/testDebugUnitTest.exec")
    )
    classDirectories.setFrom(
        files(
            buildDirectory.dir("intermediates/built_in_kotlinc/debug/compileDebugKotlin/classes"),
            buildDirectory.dir("intermediates/javac/debug/compileDebugJavaWithJavac/classes")
        ).asFileTree.matching { exclude(coverageExcludes) }
    )
    sourceDirectories.setFrom(files("src/main/java"))

    reports {
        xml.required.set(true)
        html.required.set(true)
        xml.outputLocation.set(buildDirectory.file("reports/jacoco/core/report.xml"))
        html.outputLocation.set(buildDirectory.dir("reports/jacoco/core/html"))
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
    implementation(libs.generativeai)
    implementation(libs.navigation.compose)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation("io.mockk:mockk:1.13.12")
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.okhttp)
    implementation(libs.hilt.android)
    implementation(libs.androidx.hilt.viewmodel.compose)
    ksp(libs.hilt.compiler)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.json)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(platform("com.google.firebase:firebase-bom:35.1.0"))
    implementation("com.google.firebase:firebase-analytics")
    implementation("com.google.firebase:firebase-crashlytics")
    implementation("com.google.firebase:firebase-auth")
    implementation("com.google.firebase:firebase-firestore")
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services.auth)
    implementation(libs.googleid)
    implementation(libs.kotlinx.serialization.core)

    implementation("io.coil-kt:coil-compose:2.5.0")
    implementation("com.airbnb.android:lottie-compose:6.7.1")
    implementation(libs.androidx.compose.material.icons.extended)
}
