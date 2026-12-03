package com.example.tutoriamovil2.red

import android.os.Build

object ApiConfig {
    // El emulador llega al host (donde corre `composer run dev`) por 10.0.2.2.
    // En un teléfono por USB se usa 127.0.0.1 con `adb reverse tcp:8000 tcp:8000`.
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
