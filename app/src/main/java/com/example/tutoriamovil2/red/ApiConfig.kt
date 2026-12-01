package com.example.tutoriamovil2.red

import android.os.Build

object ApiConfig {
    // El emulador llega al host (donde corre `composer run dev`) por 10.0.2.2.
    // En un teléfono por USB se usa 127.0.0.1 con `adb reverse tcp:8000 tcp:8000`.
    val HOST: String = if (esEmulador()) "10.0.2.2" else "127.0.0.1"
    val BASE_URL = "http://$HOST:8000/api/v1/"

    private fun esEmulador(): Boolean =
        Build.FINGERPRINT.startsWith("generic") ||
            Build.FINGERPRINT.contains("emulator") ||
            Build.HARDWARE.contains("ranchu") ||
            Build.HARDWARE.contains("goldfish") ||
            Build.PRODUCT.startsWith("sdk_gphone") ||
            Build.MODEL.contains("Emulator")
}
