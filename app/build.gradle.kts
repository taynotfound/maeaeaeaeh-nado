plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.taynotfound.maehnado"
    compileSdk = 36
    defaultConfig {
        applicationId = "com.taynotfound.maehnado"
        minSdk = 26
        targetSdk = 36
        versionCode = 4
        versionName = "4.0"
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    testOptions {
        unitTests.isIncludeAndroidResources = true
        unitTests.all {
            it.maxHeapSize = "2g"
            it.maxParallelForks = 3
            it.environment("EGL_PLATFORM", "surfaceless")
            it.testLogging.showStandardStreams = true
        }
    }
}

kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }

dependencies {
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.16")
    testImplementation("org.khronos:opengl-api:gl1.1-android-2.1_r1") // fehlt in Robolectric
    // Rendert die 3D-Szene im Test ohne Bildschirm (Mesa)
    val lwjgl = "3.4.3"
    for (m in listOf("lwjgl", "lwjgl-opengles", "lwjgl-egl")) testImplementation("org.lwjgl:$m:$lwjgl")
    for (m in listOf("lwjgl", "lwjgl-opengles")) testRuntimeOnly("org.lwjgl:$m:$lwjgl:natives-linux")
}
