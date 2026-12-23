plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
}

val app = AppSettings.read(rootProject.file("app.properties"))
val signing = rootProject.file("signing/signing.properties").takeIf { it.exists() }?.let(AppSettings::read)

android {
    namespace = app["id"]
    compileSdk = 37

    defaultConfig {
        applicationId = app["id"]
        minSdk = 26
        targetSdk = 36
        versionCode = maxOf(1, app["build"].toInt())
        versionName = app["version"]
        resValue("color", "brand", app["color"])
        resValue("color", "icon_background", app["icon.background"])
    }

    // Two versions of the app that can be on the same phone: one for testing, one for customers.
    flavorDimensions += "server"
    productFlavors {
        create("dev") {
            dimension = "server"
            applicationIdSuffix = ".dev"
            versionNameSuffix = "-dev"
            resValue("string", "app_name", androidString("${app["name"]} Dev"))
            buildConfigField("String", "API_URL", javaString(app["api.dev"]))
        }
        create("live") {
            dimension = "server"
            resValue("string", "app_name", androidString(app["name"]))
            buildConfigField("String", "API_URL", javaString(app["api.live"]))
        }
    }

    signingConfigs {
        if (signing != null) {
            create("store") {
                storeFile = rootProject.file("signing/${signing["file"]}")
                storePassword = signing["password"]
                keyAlias = signing["alias"]
                keyPassword = signing["password"]
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            signingConfig = signingConfigs.findByName("store")
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
        resValues = true
    }

    testOptions.unitTests.isIncludeAndroidResources = true
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.material3)
    implementation(libs.compose.tooling.preview)
    implementation(libs.activity.compose)
    implementation(libs.lifecycle.viewmodel.compose)
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.navigation.compose)
    implementation(libs.splashscreen)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)
    implementation(libs.serialization.json)
    implementation(libs.retrofit)
    implementation(libs.retrofit.serialization)
    debugImplementation(libs.compose.tooling)
    debugImplementation(libs.compose.test.manifest)

    testImplementation(platform(libs.compose.bom))
    testImplementation(libs.junit)
    testImplementation(libs.androidx.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.coroutines.test)
    testImplementation(libs.compose.test.junit4)
}
