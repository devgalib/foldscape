package app.foldscape.data.weather

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import app.foldscape.core.model.Place
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

/** One-off approximate location, only ever read when the user asks for it. */
class DeviceLocation(
    private val context: Context,
) {
    fun isPermitted(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    /** @return the current place, or null when location is off, denied or unavailable. */
    suspend fun current(label: String): Place? {
        if (!isPermitted()) return null
        val manager = context.getSystemService(LocationManager::class.java) ?: return null
        val provider =
            listOf(LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER, LocationManager.GPS_PROVIDER)
                .firstOrNull { manager.allProviders.contains(it) && manager.isProviderEnabled(it) } ?: return null
        val location = withTimeoutOrNull(TIMEOUT_MILLIS) { request(manager, provider) } ?: return null
        return Place(label, location.latitude, location.longitude)
    }

    @Suppress("MissingPermission") // Checked by the only caller.
    private suspend fun request(
        manager: LocationManager,
        provider: String,
    ): Location? =
        manager.getLastKnownLocation(provider) ?: suspendCancellableCoroutine { continuation ->
            val signal = CancellationSignal()
            continuation.invokeOnCancellation { signal.cancel() }
            LocationManagerCompat.getCurrentLocation(manager, provider, signal, ContextCompat.getMainExecutor(context)) {
                if (continuation.isActive) continuation.resume(it)
            }
        }

    private companion object {
        const val TIMEOUT_MILLIS = 15_000L
    }
}
