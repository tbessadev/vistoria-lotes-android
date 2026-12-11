package br.ufc.vistoria.data

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

/** GPS funciona sem internet: usa o receptor do aparelho. */
object Localizacao {
    @SuppressLint("MissingPermission")
    suspend fun atual(context: Context, timeoutMs: Long = 60_000): Location? {
        val client = LocationServices.getFusedLocationProviderClient(context)
        val cts = CancellationTokenSource()
        return try {
            withTimeoutOrNull(timeoutMs) {
                client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.token).await()
            } ?: client.lastLocation.await()
        } catch (e: Exception) {
            null
        } finally {
            cts.cancel()
        }
    }

    @SuppressLint("MissingPermission")
    suspend fun ultima(context: Context): Location? = try {
        LocationServices.getFusedLocationProviderClient(context).lastLocation.await()
    } catch (e: Exception) {
        null
    }
}
