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

package com.launcherfacil.cuidador

import android.app.Activity
import android.app.AlertDialog
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.Locale
import kotlin.concurrent.thread

/**
 * Actualizaciones de la app del cuidador desde el servidor de LlamaditApp
 * (BuildConfig.UPDATE_URL + "version.json", clave "caregiver"; el mismo archivo que usa el
 * launcher con la clave "launcher").
 *
 * Se mira al abrir o volver a la app (como mucho cada hora) y en segundo plano cada pocas
 * horas (UpdateCheckJob, que avisa con una notificación). Si hay una versión nueva, se
 * pregunta al cuidador; la portada de la web también la enseña (appUpdateInfo).
 *
 * La primera vez Android pide que se permita a esta app instalar aplicaciones y que se
 * confirme la instalación. Desde Android 12, una vez que la propia app ha instalado una
 * versión (pasa a ser su "instaladora"), las siguientes se instalan sin esa confirmación.
 * Android solo acepta la versión nueva si está firmada con la misma clave, y además se
 * comprueba la huella SHA-256 que publica el servidor.
 */
object AppUpdater {
    private const val MANIFEST_KEY = "caregiver"
    private const val TIMEOUT_MS = 20_000
    private const val PREFS = "updates"
    private const val CHECK_EVERY_MS = 60 * 60 * 1000L
    /** "Más tarde" vale un día: después se vuelve a preguntar por la misma versión. */
    private const val POSTPONE_MS = 24 * 60 * 60 * 1000L
    private const val KEY_AVAILABLE = "available"
    /** La web vuelve a dibujar la portada cuando cambia lo que se sabe (window.onAppUpdate). */
    @Volatile var onChanged: (() -> Unit)? = null
    private const val ACTION_RESULT = "com.launcherfacil.cuidador.UPDATE_RESULT"

    data class Release(
        val versionCode: Long,
        val versionName: String,
        val url: String,
        val sha256: String,
        val size: Long,
        val notes: String
    )

    private val main = Handler(Looper.getMainLooper())
    @Volatile private var busy = false
    /** Versión que se quería instalar cuando se fue a dar el permiso de instalar apps. */
    private var pendingAfterPermission: Release? = null
    /**
     * Confirmación de Android ("¿Quieres actualizar esta app?") que no se pudo enseñar porque
     * la app estaba en segundo plano (Android no deja abrir pantallas desde ahí): sale al volver.
     */
    @Volatile private var pendingConfirm: Intent? = null
    /** La pantalla de la app, mientras está a la vista (entre onResume y onPause). */
    @Volatile private var visible: java.lang.ref.WeakReference<Activity>? = null

    val isConfigured get() = BuildConfig.UPDATE_URL.isNotBlank()

    fun installedVersionName(context: Context): String =
        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: ""

    private fun installedVersionCode(context: Context): Long {
        val info = context.packageManager.getPackageInfo(context.packageName, 0)
        return if (Build.VERSION.SDK_INT >= 28) info.longVersionCode else @Suppress("DEPRECATION") info.versionCode.toLong()
    }

    /**
     * Al abrir o volver a la app: como mucho cada hora mira si hay una versión nueva y, si la
     * hay y el cuidador no ha dicho "Más tarde" hace menos de un día, pregunta si se instala.
     * [force] (al tocar la notificación): mira ya y pregunta siempre.
     */
    fun checkOnStart(activity: Activity, force: Boolean = false) {
        if (!isConfigured) return
        val prefs = activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        if (!force && now - prefs.getLong("checkedAt", 0) < CHECK_EVERY_MS) return
        prefs.edit().putLong("checkedAt", now).apply()
        fetchAsync(activity) { release, _ ->
            if (release == null) return@fetchAsync
            val postponed = release.versionCode == prefs.getLong("postponed", -1) &&
                now - prefs.getLong("postponedAt", 0) < POSTPONE_MS
            if (force || !postponed) offer(activity, release)
        }
    }

    /** Para la portada de la web: la versión nueva que hay (JSON), o "" si está al día. */
    fun availableJson(context: Context): String {
        val saved = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_AVAILABLE, null) ?: return ""
        return runCatching {
            val json = JSONObject(saved)
            if (json.getLong("versionCode") > installedVersionCode(context)) {
                JSONObject().put("versionName", json.getString("versionName")).put("notes", json.optString("notes")).toString()
            } else ""
        }.getOrDefault("")
    }

    /** "Actualizar esta app" en la portada de la web: vuelve a mirar el servidor e instala. */
    fun installNow(activity: Activity) {
        if (busy) {
            checkNow(activity)
            return
        }
        fetchAsync(activity) { release, error ->
            when {
                error != null -> toast(activity, activity.getString(R.string.app_update_failed, error))
                release == null -> toast(activity, activity.getString(R.string.app_update_latest))
                else -> start(activity, release)
            }
        }
    }

    /** Guarda la última versión encontrada (o nada, si está al día). */
    private fun remember(context: Context, release: Release?) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val before = prefs.getString(KEY_AVAILABLE, null)
        val now = release?.let {
            JSONObject().put("versionCode", it.versionCode).put("versionName", it.versionName).put("notes", it.notes).toString()
        }
        if (before == now) return
        prefs.edit().putString(KEY_AVAILABLE, now).apply()
        main.post { onChanged?.invoke() }
    }

    /** Desde segundo plano (UpdateCheckJob): la versión nueva, o null. Guarda lo que encuentra. */
    internal fun fetchNewer(context: Context): Release? {
        val release = fetchRelease()?.takeIf { it.versionCode > installedVersionCode(context) }
        remember(context, release)
        return release
    }

    /** Desde la web ("Buscar actualizaciones de esta app"): siempre responde algo. */
    fun checkNow(activity: Activity) {
        if (!isConfigured) {
            toast(activity, activity.getString(R.string.app_update_not_configured))
            return
        }
        // Ya hay una descarga o una instalación en marcha.
        if (busy) {
            pendingConfirm?.let {
                pendingConfirm = null
                showConfirm(activity, it)
                return
            }
            toast(activity, activity.getString(R.string.app_update_busy))
            return
        }
        toast(activity, activity.getString(R.string.app_update_checking))
        fetchAsync(activity) { release, error ->
            when {
                error != null -> toast(activity, activity.getString(R.string.app_update_failed, error))
                release == null -> toast(activity, activity.getString(R.string.app_update_latest))
                else -> offer(activity, release)
            }
        }
    }

    /**
     * Al volver a la app: la confirmación pendiente de Android, o seguir tras dar el permiso
     * "Instalar aplicaciones desconocidas".
     */
    fun onResume(activity: Activity) {
        visible = java.lang.ref.WeakReference(activity)
        pendingConfirm?.let {
            pendingConfirm = null
            showConfirm(activity, it)
            return
        }
        val release = pendingAfterPermission ?: return
        pendingAfterPermission = null
        if (activity.packageManager.canRequestPackageInstalls()) download(activity, release)
    }

    /**
     * Abre la confirmación encima de la app (en su misma tarea y cuando ya está a la vista:
     * en una tarea aparte se quedaba detrás al volver a la app).
     */
    private fun showConfirm(activity: Activity, confirm: Intent) {
        confirm.flags = confirm.flags and Intent.FLAG_ACTIVITY_NEW_TASK.inv()
        activity.window.decorView.post {
            runCatching { activity.startActivity(confirm) }.onFailure { busy = false }
        }
    }

    fun onPause() {
        visible = null
    }

    private fun fetchAsync(activity: Activity, done: (Release?, String?) -> Unit) {
        thread(name = "AppUpdater") {
            val result = runCatching { fetchRelease() }
            val release = result.getOrNull()?.takeIf { it.versionCode > installedVersionCode(activity) }
            if (result.isSuccess) remember(activity, release)
            main.post {
                if (!activity.isFinishing && !activity.isDestroyed) {
                    done(release, result.exceptionOrNull()?.let { it.message ?: it.javaClass.simpleName })
                }
            }
        }
    }

    private fun offer(activity: Activity, release: Release) {
        if (busy) return
        val message = buildString {
            append(activity.getString(R.string.app_update_message, release.versionName, installedVersionName(activity)))
            if (release.notes.isNotBlank()) append("\n\n").append(release.notes)
        }
        AlertDialog.Builder(activity)
            .setTitle(R.string.app_update_title)
            .setMessage(message)
            .setPositiveButton(R.string.app_update_now) { _, _ -> start(activity, release) }
            .setNegativeButton(R.string.app_update_later) { _, _ ->
                activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                    .putLong("postponed", release.versionCode).putLong("postponedAt", System.currentTimeMillis()).apply()
            }
            .show()
    }

    private fun start(activity: Activity, release: Release) {
        if (activity.packageManager.canRequestPackageInstalls()) {
            download(activity, release)
            return
        }
        // Una vez: Android exige que el usuario permita a esta app instalar otras.
        AlertDialog.Builder(activity)
            .setMessage(R.string.app_update_permission)
            .setPositiveButton(android.R.string.ok) { _, _ ->
                pendingAfterPermission = release
                activity.startActivity(
                    Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${activity.packageName}"))
                )
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    /** Descarga el APK dentro de una sesión de PackageInstaller, con una barra de progreso. */
    private fun download(activity: Activity, release: Release) {
        if (busy) return
        busy = true
        val bar = ProgressBar(activity, null, android.R.attr.progressBarStyleHorizontal).apply { max = 100 }
        val label = TextView(activity).apply { text = activity.getString(R.string.app_update_downloading, 0) }
        val pad = (20 * activity.resources.displayMetrics.density).toInt()
        val box = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, 0)
            addView(label)
            addView(bar)
        }
        val dialog = AlertDialog.Builder(activity)
            .setTitle(R.string.app_update_title)
            .setView(box)
            .setCancelable(false)
            .show()
        val app = activity.applicationContext
        thread(name = "AppUpdater") {
            var session: PackageInstaller.Session? = null
            try {
                val installer = app.packageManager.packageInstaller
                val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
                    setAppPackageName(app.packageName)
                    if (release.size > 0) setSize(release.size)
                    // Sin la confirmación de Android si esta app ya es la que instaló la versión
                    // actual (desde la segunda actualización). Si no, Android la pide igual.
                    if (Build.VERSION.SDK_INT >= 31) setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
                }
                val id = installer.createSession(params)
                session = installer.openSession(id)
                val digest = MessageDigest.getInstance("SHA-256")
                val connection = (URL(release.url).openConnection() as HttpURLConnection).apply {
                    connectTimeout = TIMEOUT_MS
                    readTimeout = TIMEOUT_MS
                }
                try {
                    check(connection.responseCode == 200) { "HTTP ${connection.responseCode}" }
                    val total = release.size.takeIf { it > 0 } ?: connection.contentLengthLong
                    var done = 0L
                    var shown = -1
                    connection.inputStream.use { input ->
                        session.openWrite("app.apk", 0, total.coerceAtLeast(-1)).use { out ->
                            val buffer = ByteArray(64 * 1024)
                            while (true) {
                                val n = input.read(buffer)
                                if (n < 0) break
                                out.write(buffer, 0, n)
                                digest.update(buffer, 0, n)
                                done += n
                                val percent = if (total > 0) (done * 100 / total).toInt().coerceIn(0, 100) else 0
                                if (percent != shown) {
                                    shown = percent
                                    main.post {
                                        bar.progress = percent
                                        label.text = activity.getString(R.string.app_update_downloading, percent)
                                    }
                                }
                            }
                            session.fsync(out)
                        }
                    }
                } finally {
                    connection.disconnect()
                }
                val sha = digest.digest().joinToString("") { "%02x".format(it) }
                check(sha.equals(release.sha256, ignoreCase = true)) { app.getString(R.string.app_update_bad_file) }
                val flags = PendingIntent.FLAG_UPDATE_CURRENT or
                    (if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0)
                val callback = PendingIntent.getBroadcast(
                    app, 0, Intent(ACTION_RESULT).setClass(app, AppUpdateResultReceiver::class.java), flags
                )
                session.commit(callback.intentSender)
                session.close()
                session = null
                main.post { dialog.dismiss() }
            } catch (e: Exception) {
                session?.abandon()
                busy = false
                main.post {
                    dialog.dismiss()
                    toast(activity, app.getString(R.string.app_update_failed, e.message ?: e.javaClass.simpleName))
                }
            }
        }
    }

    internal fun onInstallResult(context: Context, intent: Intent) {
        when (val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
            // Lo normal aquí: la confirmación de Android ("¿Quieres actualizar esta app?").
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                @Suppress("DEPRECATION")
                val confirm = if (Build.VERSION.SDK_INT >= 33) {
                    intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
                } else {
                    intent.getParcelableExtra(Intent.EXTRA_INTENT)
                }
                if (confirm == null) {
                    busy = false
                    return
                }
                // Encima de la app (si se sale y se vuelve, sigue ahí). Desde segundo plano
                // Android no la abriría: se guarda para cuando vuelva.
                val activity = visible?.get()
                if (activity != null) main.post { showConfirm(activity, confirm) } else pendingConfirm = confirm
            }
            // Si sale bien, Android cierra la app para sustituirla: no llega a verse nada.
            PackageInstaller.STATUS_SUCCESS -> busy = false
            else -> {
                busy = false
                if (status == PackageInstaller.STATUS_FAILURE_ABORTED) return // "Cancelar" en la confirmación
                val message = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE) ?: "($status)"
                toast(context, context.getString(R.string.app_update_failed, message))
            }
        }
    }

    private fun fetchRelease(): Release? {
        val url = BuildConfig.UPDATE_URL.trimEnd('/') + "/version.json"
        check(BuildConfig.DEBUG || url.startsWith("https://")) { "https" }
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            useCaches = false
            setRequestProperty("Cache-Control", "no-cache")
        }
        try {
            check(connection.responseCode == 200) { "HTTP ${connection.responseCode}" }
            val text = connection.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(text).optJSONObject(MANIFEST_KEY) ?: return null
            val apk = URL(URL(url), json.getString("url")).toString()
            check(BuildConfig.DEBUG || apk.startsWith("https://")) { "https" }
            val sha = json.getString("sha256")
            check(sha.length == 64) { "sha256" }
            return Release(
                versionCode = json.getLong("versionCode"),
                versionName = json.getString("versionName"),
                url = apk,
                sha256 = sha,
                size = json.optLong("size", 0),
                notes = notesFor(json.opt("notes"))
            )
        } finally {
            connection.disconnect()
        }
    }

    /** Las novedades en el idioma del móvil (si no, en español o en inglés). */
    private fun notesFor(notes: Any?): String = when (notes) {
        is String -> notes
        is JSONObject -> {
            val lang = Locale.getDefault().language
            listOf(lang, "es", "en").firstNotNullOfOrNull { notes.optString(it).takeIf { s -> s.isNotBlank() } }
                ?: notes.keys().asSequence().firstOrNull()?.let { notes.optString(it) }.orEmpty()
        }
        else -> ""
    }

    private fun toast(context: Context, text: String) =
        main.post { Toast.makeText(context.applicationContext, text, Toast.LENGTH_LONG).show() }
}

/** Resultado de PackageInstaller (la confirmación, o un error). */
class AppUpdateResultReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = AppUpdater.onInstallResult(context, intent)
}
