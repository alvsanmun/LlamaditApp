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

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import android.text.format.DateUtils
import android.util.Log
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.concurrent.thread

/**
 * Avisos al cuidador aunque la app esté cerrada: cada cierto tiempo (lo elige él; de serie,
 * 2 horas) mira en el proyecto de Firebase de cada familia lo que ha pasado en sus móviles y
 * lo que es nuevo sale como notificación. No hay ningún servidor de LlamaditApp: se pregunta
 * directamente a Firestore (REST) con la misma sesión anónima que usa la web, que le pasa los
 * datos con [setAccounts]. Se usa una alarma y no JobScheduler porque a las apps que se abren
 * poco Android les retrasa los trabajos hasta un día.
 */
object Alerts {
    private const val TAG = "Alerts"
    const val EXTRA_DEVICE = "com.launcherfacil.cuidador.DEVICE"
    const val DEFAULT_MINUTES = 120
    /** Cada cuánto se puede elegir (0 = no revisar). */
    private val MINUTES = setOf(0, 15, 30, 60, 120, 240, 360, 720, 1440)
    val KINDS = listOf("sos", "pills", "stock", "battery", "home", "offline")
    /** Sin publicar su estado este tiempo: puede estar apagado o sin cobertura. */
    private const val OFFLINE_HOURS = 6L
    private const val CHANNEL_SOS = "sos"
    private const val CHANNEL = "alerts"

    private val lock = Any()

    private fun prefs(context: Context) = context.getSharedPreferences("alerts", Context.MODE_PRIVATE)

    private fun minutes(context: Context) = prefs(context).getInt("minutes", DEFAULT_MINUTES)

    private fun kinds(context: Context): Set<String> = prefs(context).getStringSet("kinds", KINDS.toSet()).orEmpty()

    private fun json(context: Context, key: String) = JSONObject(prefs(context).getString(key, "{}")!!)

    /** Para la pantalla Notificaciones de la web. */
    fun configJson(context: Context): String = JSONObject()
        .put("minutes", minutes(context))
        .put("kinds", JSONArray(kinds(context)))
        .put("lastCheck", prefs(context).getLong("lastCheck", 0))
        .put("failed", prefs(context).getBoolean("failed", false))
        .put("allowed", allowed(context))
        .put("unrestricted", context.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(context.packageName))
        .toString()

    fun configure(context: Context, text: String) {
        val o = JSONObject(text)
        val edit = prefs(context).edit()
        if (o.has("minutes")) o.getInt("minutes").takeIf { it in MINUTES }?.let { edit.putInt("minutes", it) }
        o.optJSONArray("kinds")?.let { a -> edit.putStringSet("kinds", (0 until a.length()).map { a.getString(it) }.filter { it in KINDS }.toSet()) }
        edit.apply()
        schedule(context)
    }

    /**
     * Las familias que cuida (`accounts`: proyecto, clave, usuario y permiso de renovación de su
     * sesión anónima) y sus alias (`names`: "proyecto/móvil" → nombre). Se guardan solo aquí.
     */
    fun setAccounts(context: Context, text: String) {
        val o = JSONObject(text)
        prefs(context).edit()
            .putString("accounts", o.getJSONArray("accounts").toString())
            .putString("names", (o.optJSONObject("names") ?: JSONObject()).toString())
            .apply()
        schedule(context)
    }

    /** El cuidador ya ha visto en la app lo que pasó hasta [at]: no hace falta avisarle. */
    fun markSeen(context: Context, device: String, at: String) {
        val time = runCatching { Instant.parse(at) }.getOrNull() ?: return
        // Puede haber una revisión en marcha: no se bloquea la web por ella.
        thread { synchronized(lock) { advance(context, device, time) } }
    }

    private fun advance(context: Context, device: String, time: Instant) {
        val seen = json(context, "seen")
        val old = seen.optString(device).takeIf { it.isNotEmpty() }?.let(Instant::parse)
        if (old == null || time.isAfter(old)) prefs(context).edit().putString("seen", seen.put(device, time.toString()).toString()).commit()
    }

    /** Programa la próxima revisión (o la quita si no hay nada que revisar). */
    fun schedule(context: Context) {
        val alarms = context.getSystemService(AlarmManager::class.java)
        val pending = PendingIntent.getBroadcast(
            context, 0, Intent(context, AlertsReceiver::class.java).setAction(AlertsReceiver.ACTION_CHECK),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val every = minutes(context)
        if (every == 0 || JSONArray(prefs(context).getString("accounts", "[]")).length() == 0) {
            alarms.cancel(pending)
            return
        }
        val now = System.currentTimeMillis()
        val at = (prefs(context).getLong("lastCheck", 0) + every * 60_000L).coerceIn(now + 60_000, now + every * 60_000L)
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
    }

    /** Revisa todas las familias. Devuelve cuántos avisos nuevos hay, o -1 si alguna ha fallado. */
    fun check(context: Context): Int = synchronized(lock) {
        val accounts = JSONArray(prefs(context).getString("accounts", "[]"))
        var count = 0
        var failed = false
        for (i in 0 until accounts.length()) {
            val a = accounts.getJSONObject(i)
            try {
                count += checkFamily(context, a)
            } catch (e: Exception) {
                failed = true
                Log.w(TAG, "No se pudo revisar una familia: ${e.message}")
            }
        }
        prefs(context).edit().putLong("lastCheck", System.currentTimeMillis()).putBoolean("failed", failed).commit()
        schedule(context)
        Log.i(TAG, "Revisión hecha: $count avisos${if (failed) ", con fallos" else ""}")
        if (failed && count == 0) -1 else count
    }

    private data class Line(val kind: String, val text: String, val at: Instant?)

    private fun checkFamily(context: Context, account: JSONObject): Int {
        val pid = account.getString("pid")
        val token = request(
            "https://securetoken.googleapis.com/v1/token?key=" + URLEncoder.encode(account.getString("key"), "UTF-8"), null,
            "grant_type=refresh_token&refresh_token=" + URLEncoder.encode(account.getString("token"), "UTF-8"),
            "application/x-www-form-urlencoded"
        ).let { JSONObject(it).getString("id_token") }
        val root = "https://firestore.googleapis.com/v1/projects/$pid/databases/(default)/documents"
        val devices = query("$root:runQuery", token, JSONObject()
            .put("from", JSONArray().put(JSONObject().put("collectionId", "devices")))
            .put("where", filter("caregivers", "ARRAY_CONTAINS", "stringValue", account.getString("uid")))
            .put("select", JSONObject().put("fields", JSONArray(listOf("state.name", "state.lastSeen").map { JSONObject().put("fieldPath", it) }))))
        var count = 0
        for (d in devices) {
            val id = d.getString("name").substringAfterLast('/')
            val state = d.optJSONObject("fields")?.optJSONObject("state")?.optJSONObject("mapValue")?.optJSONObject("fields") ?: JSONObject()
            count += checkDevice(context, root, token, "$pid/$id", id, state)
        }
        return count
    }

    private fun checkDevice(context: Context, root: String, token: String, key: String, id: String, state: JSONObject): Int {
        val wanted = kinds(context)
        val lines = mutableListOf<Line>()
        val since = json(context, "seen").optString(key)
        if (since.isEmpty()) {
            // Primera vez que se ve este móvil: lo que pasó antes no es nuevo.
            advance(context, key, Instant.now())
        } else {
            val events = query("$root/devices/$id:runQuery", token, JSONObject()
                .put("from", JSONArray().put(JSONObject().put("collectionId", "events")))
                .put("where", filter("at", "GREATER_THAN", "timestampValue", since))
                .put("orderBy", JSONArray().put(JSONObject().put("field", JSONObject().put("fieldPath", "at")).put("direction", "DESCENDING")))
                .put("limit", 30))
            for (e in events) {
                val f = e.getJSONObject("fields")
                val at = Instant.parse(f.getJSONObject("at").getString("timestampValue"))
                advance(context, key, at)
                describe(context, f, at)?.let { lines.add(it) }
            }
        }
        val lastSeen = state.optJSONObject("lastSeen")?.optString("timestampValue")?.takeIf { it.isNotEmpty() }
        if (lastSeen != null && "offline" in wanted) {
            // Una vez por desconexión: hasta que vuelva a dar señales no se repite.
            val reported = json(context, "offline")
            val at = Instant.parse(lastSeen)
            if (at.isBefore(Instant.now().minusSeconds(OFFLINE_HOURS * 3600)) && reported.optString(key) != lastSeen) {
                lines.add(Line("offline", context.getString(R.string.alert_offline, whenText(context, at)), null))
                prefs(context).edit().putString("offline", reported.put(key, lastSeen).toString()).commit()
            }
        }
        val news = lines.filter { it.kind in wanted }
        if (news.isEmpty()) return 0
        val name = json(context, "names").optString(key).ifEmpty { state.optJSONObject("name")?.optString("stringValue").orEmpty() }
            .ifEmpty { context.getString(R.string.app_name) }
        notify(context, key, name, news)
        return news.size
    }

    /** Lo que ha pasado, en el idioma del cuidador. Null = no es para avisar. */
    private fun describe(context: Context, f: JSONObject, at: Instant): Line? {
        fun text(k: String) = f.optJSONObject(k)?.optString("stringValue").orEmpty()
        fun number(k: String) = f.optJSONObject(k)?.optString("integerValue")?.toIntOrNull() ?: 0
        val (kind, what) = when (text("type")) {
            "sos" -> "sos" to context.getString(R.string.alert_sos)
            "pillsMissed" -> "pills" to context.getString(R.string.alert_pills_missed, text("time"))
            "pillsSkipped" -> "pills" to context.getString(R.string.alert_pills_skipped, text("time"))
            "pillsLow" -> "stock" to context.getString(R.string.alert_pills_low, text("time"), number("days"))
            "lowBattery" -> "battery" to context.getString(R.string.alert_battery, number("percent"))
            "goHome" -> "home" to context.getString(R.string.alert_go_home)
            "arrived" -> "home" to context.getString(R.string.alert_arrived)
            else -> return null
        }
        return Line(kind, "${whenText(context, at)} · $what", at)
    }

    private fun whenText(context: Context, at: Instant): String {
        val today = at.atZone(ZoneId.systemDefault()).toLocalDate() == LocalDate.now()
        val flags = DateUtils.FORMAT_SHOW_TIME or if (today) 0 else
            DateUtils.FORMAT_SHOW_WEEKDAY or DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_ALL
        return DateUtils.formatDateTime(context, at.toEpochMilli(), flags)
    }

    fun allowed(context: Context): Boolean =
        (Build.VERSION.SDK_INT < 33 || context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) &&
            context.getSystemService(NotificationManager::class.java).areNotificationsEnabled()

    /** Una notificación por móvil y revisión: varias líneas, de lo más nuevo a lo más viejo. */
    private fun notify(context: Context, key: String, name: String, lines: List<Line>) {
        if (!allowed(context)) return
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_SOS, context.getString(R.string.alert_channel_sos), NotificationManager.IMPORTANCE_HIGH)
        )
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, context.getString(R.string.alert_channel), NotificationManager.IMPORTANCE_DEFAULT)
        )
        val sos = lines.any { it.kind == "sos" }
        val ordered = lines.sortedByDescending { it.kind == "sos" }
        val id = prefs(context).getInt("nextId", 100)
        prefs(context).edit().putInt("nextId", if (id > 100_000) 100 else id + 1).commit()
        val open = Intent(context, MainActivity::class.java)
            .putExtra(EXTRA_DEVICE, key)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        // BigTextStyle y no InboxStyle: así las líneas largas se leen enteras.
        val style = Notification.BigTextStyle().bigText(ordered.take(7).joinToString("\n") { it.text })
        manager.notify(
            id, Notification.Builder(context, if (sos) CHANNEL_SOS else CHANNEL)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(name)
                .setContentText(ordered.first().text)
                .setStyle(style)
                .setNumber(lines.size)
                .setContentIntent(PendingIntent.getActivity(context, id, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
                .setAutoCancel(true)
                .build()
        )
    }

    // --- Firestore por REST ---

    private fun filter(field: String, op: String, type: String, value: String) = JSONObject().put("fieldFilter", JSONObject()
        .put("field", JSONObject().put("fieldPath", field)).put("op", op).put("value", JSONObject().put(type, value)))

    private fun query(url: String, token: String, query: JSONObject): List<JSONObject> {
        val rows = JSONArray(request(url, token, JSONObject().put("structuredQuery", query).toString(), "application/json"))
        return (0 until rows.length()).mapNotNull { rows.getJSONObject(it).optJSONObject("document") }
    }

    private fun request(url: String, token: String?, body: String, type: String): String {
        val c = URL(url).openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 8_000
            c.readTimeout = 8_000
            c.requestMethod = "POST"
            c.doOutput = true
            c.setRequestProperty("Content-Type", type)
            token?.let { c.setRequestProperty("Authorization", "Bearer $it") }
            c.outputStream.use { it.write(body.toByteArray()) }
            if (c.responseCode != 200) error("HTTP ${c.responseCode}")
            return c.inputStream.bufferedReader().use { it.readText() }
        } finally {
            c.disconnect()
        }
    }
}

/** La alarma de la revisión; y al encender el móvil o actualizar la app, volver a ponerla. */
class AlertsReceiver : BroadcastReceiver() {
    companion object {
        const val ACTION_CHECK = "com.launcherfacil.cuidador.CHECK_ALERTS"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val app = Lang.wrap(context.applicationContext)
        if (intent.action != ACTION_CHECK) {
            Alerts.schedule(app)
            return
        }
        val result = goAsync()
        thread(name = "Alerts") {
            try {
                Alerts.check(app)
            } catch (e: Exception) {
                Log.w("Alerts", "La revisión ha fallado", e)
                Alerts.schedule(app)
            } finally {
                result.finish()
            }
        }
    }
}
