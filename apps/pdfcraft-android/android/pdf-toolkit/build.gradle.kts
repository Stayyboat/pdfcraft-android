plugins {
    id("com.android.library")
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

val toolkitSource = rootProject.projectDir.resolve("../../../third_party/Pdf_Tools").canonicalFile

android {
    namespace = "com.yourname.pdftoolkit"
    compileSdk = 37

    defaultConfig {
        minSdk = 26
        buildConfigField("boolean", "HAS_OCR", "true")
        buildConfigField("boolean", "HAS_NETWORK_URL_TO_PDF", "true")
        buildConfigField("boolean", "HAS_MLKIT_SCANNER", "false")
        buildConfigField("String", "VERSION_NAME", "\"1.3.229\"")
        buildConfigField("int", "VERSION_CODE", "229")
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    sourceSets {
        getByName("main") {
            // AGP 9 built-in Kotlin only compiles additional Kotlin sources registered
            // through AndroidSourceSet.kotlin. The upstream toolkit stores its Kotlin files
            // under directories named "java", so register those directories here.
            val toolkitKotlinDirs = listOf(
                File(toolkitSource, "app/src/main/java"),
                File(toolkitSource, "app/src/opensource/java"),
            )
            // AGP's Android source-set Java roots are also consumed by Kotlin/KSP.
            // Register the imported .kt sources in both source roots so KSP-generated
            // Room implementations compile against their source declarations.
            java.srcDirs(*toolkitKotlinDirs.toTypedArray())
            kotlin.srcDirs(*toolkitKotlinDirs.toTypedArray())
            // Android resource source sets must point at the resource root (the folder
            // that contains values/, drawable/, xml/, and other resource-type folders).
            // Keep this module's local themes alongside the toolkit's complete resources.
            res.srcDirs(
                File(projectDir, "src/main/res"),
                File(toolkitSource, "app/src/main/res"),
            )
            assets.srcDirs(
                File(projectDir, "src/main/assets"),
                File(toolkitSource, "app/src/main/assets"),
                File(toolkitSource, "app/src/opensource/assets"),
            )
        }
    }

    packaging {
        resources {
            excludes += setOf(
                "META-INF/DEPENDENCIES", "META-INF/LICENSE", "META-INF/NOTICE",
                "META-INF/LICENSE.txt", "META-INF/NOTICE.txt", "META-INF/*.SF",
                "META-INF/*.DSA", "META-INF/*.RSA", "org/bouncycastle/pqc/**",
            )
        }
    }
}


dependencies {
    implementation(platform("androidx.compose:compose-bom:2026.09.00"))
    implementation("androidx.core:core-ktx:1.17.0")
    implementation("androidx.activity:activity-compose:1.11.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.9.4")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.9.4")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.9.4")
    implementation("androidx.documentfile:documentfile:1.0.1")
    implementation("androidx.appcompat:appcompat:1.6.1")
    implementation("androidx.recyclerview:recyclerview:1.3.2")
    implementation("androidx.exifinterface:exifinterface:1.4.1")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.navigation:navigation-compose:2.7.5")
    implementation("androidx.fragment:fragment-ktx:1.8.5")
    implementation("com.tom-roush:pdfbox-android:2.0.27.0")
    implementation("org.apache.poi:poi:5.2.5")
    implementation("org.apache.poi:poi-ooxml:5.2.5")
    implementation("org.apache.poi:poi-scratchpad:5.2.5")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")
    implementation("androidx.camera:camera-core:1.4.1")
    implementation("androidx.camera:camera-camera2:1.4.1")
    implementation("androidx.camera:camera-lifecycle:1.4.1")
    implementation("androidx.camera:camera-view:1.4.1")
    implementation("cz.adaptech.tesseract4android:tesseract4android:4.9.0")
    implementation("io.coil-kt:coil-compose:2.5.0")
    implementation("com.github.bumptech.glide:glide:4.16.0")
    ksp("com.github.bumptech.glide:ksp:4.16.0")
    implementation("com.github.yalantis:ucrop:2.2.9")
    implementation("androidx.room:room-runtime:2.8.4")
    implementation("androidx.room:room-ktx:2.8.4")
    ksp("androidx.room:room-compiler:2.8.4")
    implementation("androidx.datastore:datastore-preferences:1.0.0")
}
