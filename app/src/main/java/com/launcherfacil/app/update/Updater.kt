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

package com.launcherfacil.app.update

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import android.util.Log
import androidx.core.content.edit
import com.launcherfacil.app.BuildConfig
import com.launcherfacil.app.call.CallManager
import com.launcherfacil.app.remote.Remote
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.Locale

/**
 * Actualizaciones por internet (2026-12-05), sin ordenador.
 *
 * En el servidor de actualizaciones ([BuildConfig.UPDATE_URL], se pone al compilar con la
 * propiedad `llamaditapp.updateUrl`) hay un `version.json` con la última versión de cada
 * app ("launcher" y "caregiver") y los APK. El móvil lo consulta una vez al día y cuando
 * lo pide el cuidador, pero **nunca se actualiza solo**: lo lanza el cuidador desde el
 * panel o a distancia (orden "installUpdate").
 *
 * Como la app es Device Owner, Android instala la versión nueva sin preguntar (si no lo
 * es, enseña su confirmación). Android solo acepta un APK firmado con la misma clave, y
 * además aquí se comprueba su huella SHA-256: un servidor manipulado no puede colar otra
 * app. Al instalarse, Android cierra la app y BootReceiver (MY_PACKAGE_REPLACED) la
 * vuelve a abrir en modo quiosco.
 */
object Updater {
    private const val TAG = "Updater"
    private const val PREFS = "updates"
    private const val KEY_CHECKED = "checkedAt"
    private const val KEY_RELEASE = "release"
    private const val KEY_INSTALLING = "installing"
    private const val KEY_FROM = "installingFrom"
    private const val KEY_ERROR = "error"
    private const val CHECK_EVERY_MS = 24 * 60 * 60_000L
    private const val TIMEOUT_MS = 30_000
    /** Intentos de descarga si se corta la conexión. */
    private const val DOWNLOAD_TRIES = 6
    /** Si hay una llamada, se espera a que termine (como mucho, este tiempo). */
    private const val MAX_CALL_WAIT_MS = 3 * 60 * 60_000L

    data class Release(
        val versionCode: Long,
        val versionName: String,
        val url: String,
        val sha256: String,
        val size: Long,
        val notes: String
    )

    sealed interface State {
        data object Idle : State
        data object Checking : State
        data object UpToDate : State
        data class Available(val release: Release) : State
        data class Downloading(val release: Release, val percent: Int) : State
        data class Installing(val release: Release) : State
        data class Failed(val message: String, val release: Release?) : State
    }

    private val _state = MutableStateFlow<State>(State.Idle)
    val state: StateFlow<State> = _state
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var lastPublishedPercent = -1

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** Hay un servidor de actualizaciones en esta versión. */
    val isConfigured: Boolean get() = BuildConfig.UPDATE_URL.isNotBlank()

    fun installedVersionCode(context: Context): Long =
        context.packageManager.getPackageInfo(context.packageName, 0).longVersionCodeCompat()

    fun installedVersionName(context: Context): String =
        context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()

    @Suppress("DEPRECATION")
    private fun android.content.pm.PackageInfo.longVersionCodeCompat(): Long =
        if (Build.VERSION.SDK_INT >= 28) longVersionCode else versionCode.toLong()

    /** Al arrancar: recupera lo último que se supo (la versión nueva, si la había). */
    fun restore(context: Context) {
        if (_state.value != State.Idle) return
        val p = prefs(context)
        val release = p.getString(KEY_RELEASE, null)?.let { runCatching { parseRelease(JSONObject(it), manifestUrl()) }.getOrNull() }
        _state.value = when {
            release != null && release.versionCode > installedVersionCode(context) -> State.Available(release)
            p.getString(KEY_ERROR, null) != null -> State.Failed(p.getString(KEY_ERROR, null)!!, null)
            p.getLong(KEY_CHECKED, 0) > 0 -> State.UpToDate
            else -> State.Idle
        }
    }

    /** Busca una versión nueva si hace más de un día que no se mira. */
    fun checkIfDue(context: Context) {
        if (!isConfigured) return
        restore(context)
        val busy = _state.value is State.Downloading || _state.value is State.Installing || _state.value is State.Checking
        if (busy) return
        if (System.currentTimeMillis() - prefs(context).getLong(KEY_CHECKED, 0) < CHECK_EVERY_MS) return
        scope.launch { check(context) }
    }

    /** Pregunta al servidor si hay una versión nueva. */
    suspend fun check(context: Context): State {
        val app = context.applicationContext
        if (!isConfigured) return State.Failed(NOT_CONFIGURED, null).also { _state.value = it }
        val current = _state.value
        if (current is State.Downloading || current is State.Installing) return current
        set(app, State.Checking)
        val result = try {
            // La red, fuera del hilo principal (si no, NetworkOnMainThreadException).
            val release = withContext(Dispatchers.IO) { fetchRelease() }
            prefs(app).edit {
                putLong(KEY_CHECKED, System.currentTimeMillis())
                putString(KEY_RELEASE, release?.toJson()?.toString())
                remove(KEY_ERROR)
            }
            if (release != null && release.versionCode > installedVersionCode(app)) State.Available(release) else State.UpToDate
        } catch (e: Exception) {
            Log.w(TAG, "No se pudo consultar el servidor de actualizaciones", e)
            State.Failed(e.message ?: e.javaClass.simpleName, null)
        }
        set(app, result)
        return result
    }

    /**
     * Descarga e instala la versión nueva (si no se conoce aún, la busca antes). Devuelve
     * false si no hay ninguna versión nueva. La instalación sigue en segundo plano.
     */
    suspend fun startInstall(context: Context): Boolean {
        val app = context.applicationContext
        when (_state.value) {
            is State.Downloading, is State.Installing -> return true
            else -> Unit
        }
        // Siempre con los datos de ahora del servidor: los guardados pueden ser de un APK
        // que ya se ha vuelto a publicar (otra huella u otro tamaño).
        val checked = check(app)
        if (checked !is State.Available) return false
        scope.launch { install(app, checked.release) }
        return true
    }

    private suspend fun install(context: Context, release: Release) {
        set(context, State.Downloading(release, 0))
        var session: PackageInstaller.Session? = null
        try {
            val installer = context.packageManager.packageInstaller
            val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
                setAppPackageName(context.packageName)
                if (release.size > 0) setSize(release.size)
                if (Build.VERSION.SDK_INT >= 31) setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
            }
            val id = installer.createSession(params)
            session = installer.openSession(id)
            // Se descarga directamente en la sesión de instalación, calculando la huella.
            withContext(Dispatchers.IO) { download(release, session) { percent -> set(context, State.Downloading(release, percent)) } }

            // No se instala en mitad de una llamada (la app se cierra un momento).
            val start = System.currentTimeMillis()
            while (CallManager.call.value != null && System.currentTimeMillis() - start < MAX_CALL_WAIT_MS) delay(5_000)

            set(context, State.Installing(release))
            prefs(context).edit {
                putLong(KEY_INSTALLING, release.versionCode)
                putString(KEY_FROM, installedVersionName(context))
                remove(KEY_ERROR)
            }
            // Que la web vea "Instalando" antes de que la app se cierre.
            Remote.publishNow(context)
            val result = Intent(context, UpdateResultReceiver::class.java)
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0)
            session.commit(PendingIntent.getBroadcast(context, id, result, flags).intentSender)
            session.close()
            session = null
            Log.i(TAG, "Instalando ${release.versionName}")
        } catch (e: Exception) {
            Log.w(TAG, "No se pudo actualizar", e)
            session?.abandon()
            fail(context, e.message ?: e.javaClass.simpleName, release)
        }
    }

    /**
     * Descarga el APK dentro de la sesión de instalación. Con datos móviles la conexión se
     * corta a menudo: si pasa, se vuelve a conectar y se sigue donde iba (cabecera Range; si
     * el servidor no la admite, se saltan los bytes que ya se tenían), hasta [DOWNLOAD_TRIES].
     */
    private fun download(release: Release, session: PackageInstaller.Session, onProgress: (Int) -> Unit) {
        val digest = MessageDigest.getInstance("SHA-256")
        var done = 0L
        var total = release.size
        var lastPercent = -1
        var tries = 0
        val buffer = ByteArray(64 * 1024)
        while (true) {
            val connection = (URL(release.url).openConnection() as HttpURLConnection).apply {
                connectTimeout = TIMEOUT_MS
                readTimeout = TIMEOUT_MS
                instanceFollowRedirects = true
                if (done > 0) setRequestProperty("Range", "bytes=$done-")
            }
            try {
                val code = connection.responseCode
                check(code == 200 || code == 206) { "El servidor responde $code" }
                if (total <= 0) total = connection.contentLengthLong
                // El archivo del servidor no es el que dice version.json: no tiene arreglo reintentando.
                if (code == 200 && release.size > 0 && connection.contentLengthLong > 0 && connection.contentLengthLong != release.size) {
                    throw IllegalStateException("El APK del servidor no coincide con version.json (tamaño distinto)")
                }
                connection.inputStream.use { input ->
                    // Sin Range (200), el servidor manda el archivo entero: se salta lo que ya está.
                    if (code == 200 && done > 0) {
                        var skip = done
                        while (skip > 0) {
                            val n = input.read(buffer, 0, minOf(buffer.size.toLong(), skip).toInt())
                            check(n >= 0) { "Descarga cortada" }
                            skip -= n
                        }
                    }
                    session.openWrite("update.apk", done, if (total > 0) total - done else -1).use { output ->
                        while (true) {
                            val n = input.read(buffer)
                            if (n < 0) break
                            output.write(buffer, 0, n)
                            digest.update(buffer, 0, n)
                            done += n
                            val percent = if (total > 0) (done * 100 / total).toInt().coerceIn(0, 100) else 0
                            if (percent != lastPercent) {
                                lastPercent = percent
                                onProgress(percent)
                            }
                        }
                        session.fsync(output)
                    }
                }
                if (total > 0 && done < total) throw java.io.IOException("Descarga incompleta")
                break
            } catch (e: java.io.IOException) {
                tries++
                Log.w(TAG, "Descarga cortada en $done de $total bytes (intento $tries): ${e.message}")
                if (tries >= DOWNLOAD_TRIES) throw java.io.IOException("Descarga cortada en $done de $total bytes: ${e.message}", e)
                Thread.sleep(3_000L * tries)
            } finally {
                connection.disconnect()
            }
        }
        val hash = digest.digest().joinToString("") { "%02x".format(it) }
        check(hash.equals(release.sha256, ignoreCase = true)) { "La descarga no coincide (huella distinta)" }
    }

    /** Resultado de Android al instalar (UpdateResultReceiver). */
    internal fun onInstallResult(context: Context, status: Int, message: String?, confirm: Intent?) {
        when (status) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                // Sin Device Owner, Android pide que se confirme en pantalla.
                confirm?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)?.let { runCatching { context.startActivity(it) } }
            }
            PackageInstaller.STATUS_SUCCESS -> Log.i(TAG, "Instalada")
            else -> {
                val release = (_state.value as? State.Installing)?.release
                prefs(context).edit { remove(KEY_INSTALLING) }
                fail(context, message ?: "Error $status", release)
            }
        }
    }

    /**
     * Tras arrancar con la versión nueva (o al conectar con Firebase): si se acaba de
     * actualizar, lo apunta en la actividad del cuidador.
     */
    fun reportIfUpdated(context: Context) {
        val p = prefs(context)
        val target = p.getLong(KEY_INSTALLING, 0)
        if (target == 0L || installedVersionCode(context) < target) return
        if (!Remote.isOnline()) return
        Remote.addEvent(context, "updated", mapOf("from" to p.getString(KEY_FROM, ""), "to" to installedVersionName(context)))
        p.edit { remove(KEY_INSTALLING); remove(KEY_FROM); remove(KEY_RELEASE) }
        _state.value = State.UpToDate
    }

    private fun fail(context: Context, message: String, release: Release?) {
        prefs(context).edit { putString(KEY_ERROR, message) }
        set(context, State.Failed(message, release))
    }

    private fun set(context: Context, state: State) {
        _state.value = state
        // Al cambiar de paso, y cada 10 % de la descarga, se avisa a la web del cuidador.
        val percent = (state as? State.Downloading)?.percent
        if (percent == null || percent / 10 != lastPublishedPercent / 10) {
            lastPublishedPercent = percent ?: -1
            Remote.publishSoon(context)
        }
    }

    // --- Servidor --------------------------------------------------------------------

    private fun manifestUrl(): String = BuildConfig.UPDATE_URL.trimEnd('/') + "/version.json"

    private fun fetchRelease(): Release? {
        val url = manifestUrl()
        check(BuildConfig.DEBUG || url.startsWith("https://")) { "El servidor de actualizaciones debe usar https" }
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            useCaches = false
            setRequestProperty("Cache-Control", "no-cache")
        }
        try {
            check(connection.responseCode == 200) { "El servidor responde ${connection.responseCode}" }
            val text = connection.inputStream.bufferedReader().use { it.readText() }
            val entry = JSONObject(text).optJSONObject(MANIFEST_KEY) ?: return null
            return parseRelease(entry, url)
        } finally {
            connection.disconnect()
        }
    }

    private fun parseRelease(json: JSONObject, base: String): Release {
        val apk = URL(URL(base), json.getString("url")).toString()
        check(BuildConfig.DEBUG || apk.startsWith("https://")) { "El APK debe descargarse por https" }
        val sha = json.getString("sha256")
        check(sha.length == 64) { "Falta la huella del APK" }
        return Release(
            versionCode = json.getLong("versionCode"),
            versionName = json.getString("versionName"),
            url = apk,
            sha256 = sha,
            size = json.optLong("size", 0),
            notes = notesFor(json.opt("notes"))
        )
    }

    /** Notas de la versión: en el idioma del móvil si las hay (si no, español o inglés). */
    private fun notesFor(notes: Any?): String = when (notes) {
        is String -> notes
        is JSONObject -> {
            val lang = Locale.getDefault().language
            listOf(lang, "es", "en").firstNotNullOfOrNull { notes.optString(it).takeIf { s -> s.isNotBlank() } }
                ?: notes.keys().asSequence().firstOrNull()?.let { notes.optString(it) }.orEmpty()
        }
        else -> ""
    }

    private fun Release.toJson() = JSONObject()
        .put("versionCode", versionCode).put("versionName", versionName).put("url", url)
        .put("sha256", sha256).put("size", size).put("notes", notes)

    /** Para la web del cuidador (estado del móvil). */
    fun remoteState(context: Context): Map<String, Any?> {
        val s = _state.value
        val release = when (s) {
            is State.Available -> s.release
            is State.Downloading -> s.release
            is State.Installing -> s.release
            is State.Failed -> s.release
            else -> null
        }
        return mapOf(
            "configured" to isConfigured,
            "status" to when (s) {
                State.Idle -> "idle"
                State.Checking -> "checking"
                State.UpToDate -> "upToDate"
                is State.Available -> "available"
                is State.Downloading -> "downloading"
                is State.Installing -> "installing"
                is State.Failed -> "error"
            },
            "progress" to (s as? State.Downloading)?.percent,
            "error" to (s as? State.Failed)?.message,
            "available" to release?.let { mapOf("versionName" to it.versionName, "versionCode" to it.versionCode, "notes" to it.notes) },
            "checkedAt" to prefs(context).getLong(KEY_CHECKED, 0).takeIf { it > 0 }
        )
    }

    private const val MANIFEST_KEY = "launcher"
    const val NOT_CONFIGURED = "Esta versión no tiene servidor de actualizaciones"
}

/** Recibe de Android el resultado de la instalación. */
class UpdateResultReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
        val message = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)
        @Suppress("DEPRECATION")
        val confirm = intent.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
        Updater.onInstallResult(context.applicationContext, status, message, confirm)
    }
}
