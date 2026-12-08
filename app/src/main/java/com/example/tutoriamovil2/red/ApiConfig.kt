package com.example.tutoriamovil2.red

import android.os.Build

object ApiConfig {
    // Por defecto la app usa el servidor oficial. Para una API local se define `api.url`
    // en local.properties (p. ej. http://127.0.0.1:8000/api/v1/), solo válido en debug.
    // El emulador llega al host por 10.0.2.2; en un teléfono por USB se usa 127.0.0.1
    // con `adb reverse tcp:8000 tcp:8000`.
    val BASE_URL: String = com.example.tutoriamovil2.BuildConfig.API_BASE_URL.let {
        if (com.example.tutoriamovil2.BuildConfig.BUILD_TYPE == "debug" && esEmulador())
            it.replace("127.0.0.1", "10.0.2.2") else it
    }
    val HOST: String = java.net.URI(BASE_URL).host

    private fun esEmulador(): Boolean =
        Build.FINGERPRINT.startsWith("generic") ||
            Build.FINGERPRINT.contains("emulator") ||
            Build.HARDWARE.contains("ranchu") ||
            Build.HARDWARE.contains("goldfish") ||
            Build.PRODUCT.startsWith("sdk_gphone") ||
            Build.MODEL.contains("Emulator")
}
