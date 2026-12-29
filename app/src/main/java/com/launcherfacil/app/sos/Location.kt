/*
 * LlamaditApp
 * Copyright (C) 2026 alvsanmun
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package com.launcherfacil.app.sos

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.location.LocationRequest
import android.os.Build
import android.os.CancellationSignal
import android.os.PowerManager
import android.os.SystemClock
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume

private fun Context.has(permission: String) =
    ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED

private const val TAG = "Location"

/** A partir de esta edad, una posición ya no es "la de ahora" y hay que decirlo. */
private const val OLD_MS = 2 * 60_000L

/** Edad de la posición. Con el reloj interno: no depende de la hora del móvil. */
fun Location.ageMs(): Long =
    ((SystemClock.elapsedRealtimeNanos() - elapsedRealtimeNanos) / 1_000_000).coerceAtLeast(0)

/** Es la última conocida, no una nueva (el móvil no ha podido saber dónde está ahora). */
val Location.isOld: Boolean get() = ageMs() > OLD_MS

/**
 * Una posición puntual (nada de seguimiento continuo). Se pide a la vez al GPS, a la red y al
 * sistema que combina los dos, con la máxima precisión. Durante [gpsTimeoutMs] se espera al GPS;
 * después vale la mejor de las otras, y si aún no hay ninguna se sigue esperando la primera que
 * llegue hasta [totalMs]. Como último recurso, la última conocida: puede ser antigua ([isOld]),
 * y quien la envíe tiene que decirlo.
 */
@SuppressLint("MissingPermission")
suspend fun currentLocation(
    context: Context,
    gpsTimeoutMs: Long = 20_000,
    totalMs: Long = 40_000
): Location? {
    val fine = context.has(Manifest.permission.ACCESS_FINE_LOCATION)
    val coarse = fine || context.has(Manifest.permission.ACCESS_COARSE_LOCATION)
    if (!coarse) return null

    val lm = context.getSystemService(LocationManager::class.java) ?: return null
    val providers = buildList {
        if (fine) add(LocationManager.GPS_PROVIDER)
        if (Build.VERSION.SDK_INT >= 31) add(LocationManager.FUSED_PROVIDER)
        add(LocationManager.NETWORK_PROVIDER)
    }.filter { runCatching { lm.isProviderEnabled(it) }.getOrDefault(false) }

    // Con la pantalla apagada y sin cargador, el móvil podría dormirse a mitad de la búsqueda.
    val wakeLock = runCatching {
        context.getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "llamaditapp:location")
            .apply { acquire(totalMs + 5_000) }
    }.getOrNull()
    try {
        val fresh = if (providers.isEmpty()) null else freshLocation(context, lm, providers, gpsTimeoutMs, totalMs)
        if (fresh != null) return fresh
        val last = providers.mapNotNull { lm.getLastKnownLocation(it) }.minByOrNull { it.ageMs() }
        Log.w(TAG, "Sin posición nueva en ${totalMs / 1000} s; la última conocida es de hace ${last?.ageMs()?.div(1000)} s")
        return last
    } finally {
        runCatching { if (wakeLock?.isHeld == true) wakeLock.release() }
    }
}

private suspend fun freshLocation(
    context: Context, lm: LocationManager, providers: List<String>, gpsTimeoutMs: Long, totalMs: Long
): Location? = coroutineScope {
    val start = SystemClock.elapsedRealtime()
    val answers = Channel<Pair<String, Location?>>(Channel.UNLIMITED)
    val jobs = providers.map { provider ->
        launch {
            val location = runCatching { lm.current(context, provider, totalMs) }
                .onFailure { if (it is CancellationException) throw it }.getOrNull()
            answers.send(provider to location)
        }
    }
    var best: Location? = null
    var pending = providers.size
    while (pending > 0) {
        val elapsed = SystemClock.elapsedRealtime() - start
        // Con otra posición en la mano solo se espera al GPS su tiempo; sin ninguna, hasta el final.
        val left = (if (best != null) gpsTimeoutMs else totalMs) - elapsed
        if (left <= 0) break
        val (provider, location) = withTimeoutOrNull(left) { answers.receive() } ?: break
        pending--
        Log.i(TAG, "$provider a los ${SystemClock.elapsedRealtime() - start} ms: " +
            (location?.let { "±${it.accuracy.toInt()} m, de hace ${it.ageMs() / 1000} s" } ?: "nada"))
        if (location == null || location.isOld) continue
        best = if (best == null || location.accuracy < best.accuracy) location else best
        if (provider == LocationManager.GPS_PROVIDER) break
    }
    jobs.forEach { it.cancel() }
    best
}

@SuppressLint("MissingPermission")
private suspend fun LocationManager.current(context: Context, provider: String, maxMs: Long): Location? =
    suspendCancellableCoroutine { cont ->
        val signal = CancellationSignal()
        cont.invokeOnCancellation { signal.cancel() }
        val executor = ContextCompat.getMainExecutor(context)
        val done = { location: Location? -> if (cont.isActive) cont.resume(location) }
        if (Build.VERSION.SDK_INT >= 31) {
            val request = LocationRequest.Builder(0)
                .setQuality(LocationRequest.QUALITY_HIGH_ACCURACY)
                .setDurationMillis(maxMs)
                .build()
            getCurrentLocation(provider, request, signal, executor) { done(it) }
        } else {
            LocationManagerCompat.getCurrentLocation(this, provider, signal, executor) { done(it) }
        }
    }

fun Location.mapsLink(): String =
    String.format(Locale.US, "https://maps.google.com/?q=%.6f,%.6f", latitude, longitude)
