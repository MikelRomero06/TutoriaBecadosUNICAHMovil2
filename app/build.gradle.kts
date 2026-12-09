import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
}

// Firebase solo se activa si el equipo agregó app/google-services.json; sin él la app compila igual (sin push).
if (file("google-services.json").exists()) {
    apply(plugin = "com.google.gms.google-services")
}

// URL de la API: -PapiUrl, luego -PservidorUrl (compatibilidad), luego api.url en local.properties y por último el servidor oficial.
val apiUrl: String = run {
    val local = providers.fileContents(rootProject.layout.projectDirectory.file("local.properties"))
        .asText.orNull
        ?.let { texto -> Properties().apply { load(texto.reader()) }.getProperty("api.url") }
    val url = (providers.gradleProperty("apiUrl").orNull
        ?: providers.gradleProperty("servidorUrl").orNull
        ?: local
        ?: "https://magnusacademy.laperlatech.com/api/v1/").trim()
    require(url.startsWith("http://") || url.startsWith("https://")) { "apiUrl debe ser una URL HTTP válida" }
    "${url.trimEnd('/')}/"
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
        versionCode = 2
        versionName = "1.1.0"
        buildConfigField("String", "API_BASE_URL", "\"$apiUrl\"")

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        create("servidor") {
            initWith(getByName("debug"))
            isDebuggable = false
            applicationIdSuffix = ".servidor"
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += listOf("debug")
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
    testImplementation("org.robolectric:robolectric:4.16.1")
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
}
