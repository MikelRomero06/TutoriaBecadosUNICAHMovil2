plugins {
    alias(libs.plugins.android.application)
}

// Firebase solo se activa si el equipo agregó app/google-services.json; sin él la app compila igual (sin push).
if (file("google-services.json").exists()) {
    apply(plugin = "com.google.gms.google-services")
}

android {
    namespace = "com.example.tutoriamovil2"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.tutoriamovil2"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0.0-rc1"
        buildConfigField("String", "API_BASE_URL", "\"http://127.0.0.1:8000/api/v1/\"")

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        create("servidor") {
            initWith(getByName("debug"))
            isDebuggable = false
            applicationIdSuffix = ".servidor"
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += listOf("debug")
            val url = providers.gradleProperty("servidorUrl").getOrElse("http://192.168.1.100/api/v1/")
            require(url.startsWith("http://") || url.startsWith("https://")) { "servidorUrl debe ser una URL HTTP válida" }
            buildConfigField("String", "API_BASE_URL", "\"${url.trimEnd('/')}/\"")
        }
        release {
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        viewBinding = true
        buildConfig = true
    }
}

dependencies {
    implementation(libs.androidx.activity.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.fragment)
    implementation(libs.androidx.navigation.fragment.ktx)
    implementation(libs.androidx.navigation.ui.ktx)
    implementation(libs.material)
    implementation(libs.androidx.fragment.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.security.crypto)
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.gson)
    implementation(libs.okhttp.logging.interceptor)
    implementation(libs.kotlinx.coroutines.android)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.messaging)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
}