package io.github.des1roer.freelauncher.catalog

import android.os.Build
import java.util.Locale

/** The two real devices this app is actually tested on, per C:\dev\profiles. */
enum class KnownDevice {
    POCO_PAD,
    XIAOMI_15T,
    OTHER,
}

object DeviceProfile {

    val current: KnownDevice by lazy { detect() }

    private fun detect(): KnownDevice = bySoc() ?: byCodename() ?: KnownDevice.OTHER

    /**
     * Primary signal (API 31+, both real devices run API 36): SOC_MANUFACTURER/SOC_MODEL
     * describe the actual silicon, which is exactly our axis of concern (the nfsu2
     * fast-PGO build is compiled against specific Cortex-A720/A725 core behavior on the
     * Dimensity 8400, not against a marketing device name). HARDWARE/BOARD/DEVICE are
     * deliberately not the primary signal: those strings can vary across regional/firmware
     * builds on the same chip, where SOC_MANUFACTURER/SOC_MODEL do not.
     */
    private fun bySoc(): KnownDevice? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return null
        val manufacturer = Build.SOC_MANUFACTURER?.lowercase(Locale.ROOT)
        val model = Build.SOC_MODEL?.lowercase(Locale.ROOT)
        // Qualcomm chips report SOC_MANUFACTURER as "QTI" (Qualcomm Technologies Inc.), not
        // "Qualcomm" - confirmed on-device (POCO Pad logs manufacturer=QTI). Accepting both
        // defensively in case a future firmware reports it differently.
        val isQualcomm = manufacturer == "qti" || manufacturer == "qualcomm"
        return when {
            isQualcomm && model == "sm7435" -> KnownDevice.POCO_PAD
            manufacturer == "mediatek" && model == "mt6899" -> KnownDevice.XIAOMI_15T
            else -> null
        }
    }

    /**
     * Fallback for the (currently theoretical) case that SOC_MODEL comes back null/empty:
     * match the known product codenames directly. This never guesses in favor of a
     * chip-specific build on its own - [OTHER] stays the default for anything that doesn't
     * match one of these two devices exactly.
     */
    private fun byCodename(): KnownDevice? = when (Build.DEVICE?.lowercase(Locale.ROOT)) {
        "dizi" -> KnownDevice.POCO_PAD
        "goya" -> KnownDevice.XIAOMI_15T
        else -> null
    }
}
