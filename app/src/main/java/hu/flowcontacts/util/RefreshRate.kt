package hu.flowcontacts.util

import android.app.Activity
import android.os.Build
import android.view.Display

/**
 * Magas frissítési gyakoriság (pl. 120 Hz) kérése a kijelzőtől, hogy a görgetés és az
 * animációk folyamatosak legyenek. A rendszer (Samsungon az „Adaptív mozgásfolyamatosság”)
 * ettől még dönthet úgy, hogy energiatakarékosságból csökkenti.
 */
fun Activity.applyRefreshRate(high: Boolean) {
    @Suppress("DEPRECATION")
    val display: Display = (if (Build.VERSION.SDK_INT >= 30) display else windowManager.defaultDisplay) ?: return
    val current = display.mode
    val attrs = window.attributes
    if (high) {
        val best = display.supportedModes
            .filter { it.physicalWidth == current.physicalWidth && it.physicalHeight == current.physicalHeight }
            .maxByOrNull { it.refreshRate } ?: return
        attrs.preferredDisplayModeId = best.modeId
        attrs.preferredRefreshRate = best.refreshRate
    } else {
        attrs.preferredDisplayModeId = 0
        attrs.preferredRefreshRate = 0f
    }
    window.attributes = attrs
}
