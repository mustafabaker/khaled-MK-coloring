import java.io.File
import java.util.Base64

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

val pagesB64Dir = rootProject.file("art/pages/png_b64")
val generatedPageAssetsDir = layout.buildDirectory.dir("generated/pages-assets").get().asFile

// The page library is tracked as base64 text (art/pages/png_b64) so that it survives
// text-only tooling; decode it into PNG assets before every build.
val decodePageAssets = tasks.register("decodePageAssets") {
    description = "Decode base64 page library into PNG assets"
    group = "build"
    inputs.dir(pagesB64Dir)
    outputs.dir(generatedPageAssetsDir)
    doLast {
        val srcRoot = pagesB64Dir
        generatedPageAssetsDir.deleteRecursively()
        generatedPageAssetsDir.mkdirs()
        var count = 0
        srcRoot.walkTopDown()
            .filter { it.isFile && it.name.endsWith(".png.b64") }
            .forEach { file ->
                val rel = file.relativeTo(srcRoot).path.replace(File.separatorChar, '/').removeSuffix(".b64")
                val bytes = Base64.getMimeDecoder().decode(file.readText())
                require(bytes.size > 8 && bytes[0] == 0x89.toByte() && bytes[1] == 0x50.toByte()) {
                    "bad page payload: $rel"
                }
                val dest = File(generatedPageAssetsDir, "pages/$rel")
                dest.parentFile.mkdirs()
                dest.writeBytes(bytes)
                count++
            }
        require(count == 48) { "expected 48 decoded pages, found $count" }
    }
}

android {
    namespace = "com.khaledmk.coloring"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.khaledmk.coloring"
        minSdk = 24
        targetSdk = 35
        versionCode = 6
        versionName = "3.0.0"
        vectorDrawables { useSupportLibrary = true }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            // Sideload build for the family tablet; replace with a private keystore before publishing.
            signingConfig = signingConfigs.getByName("debug")
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true }
    sourceSets {
        getByName("main") {
            assets.srcDir(generatedPageAssetsDir)
        }
    }
    packaging {
        resources { excludes += setOf("META-INF/LICENSE.md", "META-INF/LICENSE-notice.md") }
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.10.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.6")
    implementation("androidx.core:core-ktx:1.13.1")
    debugImplementation("androidx.compose.ui:ui-tooling")
    testImplementation("junit:junit:4.13.2")
}

tasks.named("preBuild") { dependsOn(decodePageAssets) }
