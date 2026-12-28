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

package com.launcherfacil.app.pills

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.util.Log
import androidx.core.content.edit
import com.launcherfacil.app.alerts.ReminderActivity
import com.launcherfacil.app.remote.Remote
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.util.UUID

/**
 * Una pastilla que hay que tomar a una hora: la foto de su caja (en `files/pills/<id>.jpg`)
 * y cuántas, en medias (0,5 = media pastilla). Las de la misma hora forman una toma.
 */
data class PillDose(
    val id: String, val minutes: Int, val count: Float,
    /** Días de la semana que se toma: un bit por día, el lunes el 1 y el domingo el 64. */
    val days: Int = ALL_DAYS,
    /** De qué caja sale. La misma pastilla a varias horas comparte la caja (y sus existencias). */
    val box: String = id
) {
    fun isOn(date: LocalDate): Boolean = days and (1 shl (date.dayOfWeek.value - 1)) != 0
}

/** Todos los días de la semana. */
const val ALL_DAYS = 127

/** Se avisa al cuidador cuando en la caja quedan pastillas para estos días o menos. */
const val LOW_STOCK_DAYS = 7

/** Las cantidades que se pueden elegir. */
val PILL_COUNTS = listOf(0.5f, 1f, 1.5f, 2f, 2.5f, 3f, 4f, 5f)

/** "1", "½", "1½"… */
fun formatPillCount(count: Float): String {
    val whole = count.toInt()
    val half = count - whole >= 0.5f
    return when {
        whole == 0 -> "½"
        half -> "$whole½"
        else -> "$whole"
    }
}

/**
 * Cómo acabó una toma: tomada, la persona dijo que no se la toma (alguna o todas las cajas),
 * sin confirmar o sonando todavía.
 */
enum class PillStatus { TAKEN, SKIPPED, MISSED, PENDING }

/**
 * Una toma del historial: el día, la hora de la toma y, si contestó, a qué hora ([at]). Si
 * dijo que no a alguna caja, [skipped] de [total].
 */
data class PillRecord(
    val date: LocalDate, val minutes: Int, val status: PillStatus, val at: Int?,
    val skipped: Int = 0, val total: Int = 0,
    /** Las cajas de esa toma, con lo que contestó en cada una (para ver cuál se tomó). */
    val boxes: List<PillBox> = emptyList()
)

/** Una caja dentro de una toma del historial: [taken] = true tomada, false no, null sin contestar. */
data class PillBox(val id: String, val count: Float, val taken: Boolean?)

fun formatPillTime(minutes: Int): String = "%d:%02d".format(minutes / 60, minutes % 60)

class PillStore(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("pills", Context.MODE_PRIVATE)

    var enabled: Boolean
        get() = prefs.getBoolean("enabled", false)
        set(value) = prefs.edit { putBoolean("enabled", value) }

    val doses: List<PillDose>
        get() {
            val array = JSONArray(prefs.getString("doses", "[]"))
            return (0 until array.length()).map { i ->
                val o = array.getJSONObject(i)
                val id = o.getString("id")
                PillDose(id, o.getInt("minutes"), o.getDouble("count").toFloat(), o.optInt("days", ALL_DAYS), o.optString("box", id))
            }.sortedBy { it.minutes }
        }

    private fun save(list: List<PillDose>) {
        val array = JSONArray()
        list.forEach {
            array.put(
                JSONObject().put("id", it.id).put("minutes", it.minutes).put("count", it.count.toDouble())
                    .put("days", it.days).put("box", it.box)
            )
        }
        prefs.edit { putString("doses", array.toString()) }
    }

    /** Las horas con alguna pastilla, de la mañana a la noche. */
    val times: List<Int> get() = doses.map { it.minutes }.distinct().sorted()

    /** Las pastillas de una hora, en el orden en que se añadieron. */
    fun dosesAt(minutes: Int): List<PillDose> {
        val array = JSONArray(prefs.getString("doses", "[]"))
        val order = (0 until array.length()).map { array.getJSONObject(it).getString("id") }
        return doses.filter { it.minutes == minutes }.sortedBy { order.indexOf(it.id) }
    }

    /** Las que tocan un día a esa hora (según los días de la semana de cada una). */
    fun dosesDue(minutes: Int, date: LocalDate): List<PillDose> = dosesAt(minutes).filter { it.isOn(date) }

    /** Sin foto nueva, una pastilla de la misma caja que otra se queda con la foto de esa otra. */
    fun add(minutes: Int, count: Float, photo: Bitmap?, days: Int = ALL_DAYS, box: String? = null): PillDose {
        val id = UUID.randomUUID().toString().take(12)
        val dose = PillDose(id, minutes, count, days, box ?: id)
        val picture = photo ?: doses.firstOrNull { it.box == dose.box }?.let { loadPhoto(it.id) }
        save(doses + dose)
        picture?.let { savePhoto(dose.id, it) }
        return dose
    }

    fun update(id: String, minutes: Int, count: Float, photo: Bitmap?, days: Int? = null, box: String? = null) {
        val picture = photo ?: if (hasPhoto(id) || box == null) null
        else doses.firstOrNull { it.box == box && it.id != id }?.let { loadPhoto(it.id) }
        save(doses.map { if (it.id == id) it.copy(minutes = minutes, count = count, days = days ?: it.days, box = box ?: it.box) else it })
        picture?.let { savePhoto(id, it) }
        pruneStock()
    }

    // --- Existencias: cuántas pastillas quedan en cada caja (opcional) ---

    private fun stockJson() = JSONObject(prefs.getString("stock", "{}")!!)

    /** Cuántas quedan en la caja, o null si no se lleva la cuenta. */
    fun stock(box: String): Float? = stockJson().let { if (it.has(box)) it.getDouble(box).toFloat() else null }

    /** El cuidador apunta cuántas hay (al empezar o al comprar otra caja). Null = no llevar la cuenta. */
    fun setStock(box: String, left: Float?) {
        val json = stockJson()
        if (left == null) json.remove(box) else json.put(box, left.coerceIn(0f, 9999f).toDouble())
        prefs.edit { putString("stock", json.toString()) }
        // Si ha repuesto la caja, el próximo aviso vuelve a contar.
        if (!isLow(box)) prefs.edit { putStringSet("lowReported", lowReported() - box) }
    }

    /** Días enteros que duran las que quedan, contando todas las horas que salen de esa caja. */
    fun daysLeft(box: String): Int? {
        val left = stock(box) ?: return null
        val weekly = doses.filter { it.box == box }.sumOf { it.count.toDouble() * Integer.bitCount(it.days) }
        return if (weekly <= 0) null else (left * 7 / weekly).toInt()
    }

    fun isLow(box: String): Boolean = daysLeft(box)?.let { it <= LOW_STOCK_DAYS } ?: false

    private fun lowReported(): Set<String> = prefs.getStringSet("lowReported", emptySet()).orEmpty()

    /** Descuenta las que se ha tomado y devuelve las cajas que acaban de quedarse con pocas. */
    fun consume(taken: List<PillDose>): List<PillDose> {
        val json = stockJson()
        taken.filter { json.has(it.box) }.forEach { json.put(it.box, (json.getDouble(it.box) - it.count).coerceAtLeast(0.0)) }
        prefs.edit { putString("stock", json.toString()) }
        val low = taken.distinctBy { it.box }.filter { isLow(it.box) && it.box !in lowReported() }
        if (low.isNotEmpty()) prefs.edit { putStringSet("lowReported", lowReported() + low.map { it.box }) }
        return low
    }

    /** Olvida las existencias de las cajas que ya no usa ninguna pastilla. */
    private fun pruneStock() {
        val used = doses.map { it.box }.toSet()
        val json = stockJson()
        json.keys().asSequence().toList().filter { it !in used }.forEach { json.remove(it) }
        prefs.edit {
            putString("stock", json.toString())
            putStringSet("lowReported", lowReported().filter { it in used }.toSet())
        }
    }

    fun remove(id: String) {
        save(doses.filter { it.id != id })
        pruneStock()
        // La foto se queda mientras salga en el historial, para saber qué pastilla era.
        if (id !in historyPhotoIds()) photoFile(id).delete()
    }

    private fun historyPhotoIds(): Set<String> = history().flatMap { r -> r.boxes.map { it.id } }.toSet()

    /** Las cajas con foto que hay que tener: las de ahora y las que salen en el historial. */
    fun photoIds(): List<String> = (doses.map { it.id } + historyPhotoIds()).distinct().filter { hasPhoto(it) }

    /** Foto pequeña (para el historial), con caché: no se decodifican fotos enteras en la lista. */
    fun loadThumb(id: String): Bitmap? {
        thumbs[id]?.let { return it }
        val file = photoFile(id).takeIf { it.exists() } ?: return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.path, bounds)
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= 200) sample *= 2
        val bitmap = BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply { inSampleSize = sample }) ?: return null
        thumbs[id] = bitmap
        return bitmap
    }

    fun photoFile(id: String) = File(appContext.filesDir, "pills/$id.jpg")

    fun hasPhoto(id: String) = photoFile(id).exists()

    fun loadPhoto(id: String): Bitmap? = photoFile(id).takeIf { it.exists() }?.let { BitmapFactory.decodeFile(it.path) }

    private fun savePhoto(id: String, bitmap: Bitmap) {
        thumbs.remove(id)
        val file = photoFile(id).apply { parentFile?.mkdirs() }
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 85, it) }
    }

    /** Si la toma de esa hora de ese día ya se ha confirmado. */
    fun isTaken(minutes: Int, date: LocalDate): Boolean = prefs.getString("taken_$minutes", null) == date.toString()

    fun markTaken(minutes: Int, date: LocalDate) = prefs.edit { putString("taken_$minutes", date.toString()) }

    /** Ya se ha avisado al cuidador de que ese día no se ha confirmado esa toma. */
    fun missedReported(minutes: Int, date: LocalDate): Boolean = prefs.getString("missed_$minutes", null) == date.toString()

    fun markMissedReported(minutes: Int, date: LocalDate) = prefs.edit { putString("missed_$minutes", date.toString()) }

    // --- Historial: para que el cuidador sepa si se las está tomando ---

    /**
     * Apunta cómo va la toma de [date] a esa hora. Una toma confirmada no cambia, y "sonando"
     * no pisa lo que ya hubiera.
     */
    fun record(minutes: Int, date: LocalDate, status: PillStatus, answers: Map<String, Boolean> = emptyMap()) {
        val list = history(convertOld = false).toMutableList()
        val i = list.indexOfFirst { it.date == date && it.minutes == minutes }
        val old = list.getOrNull(i)
        // Lo que contestó la persona (tomada o no) ya no cambia.
        if (old?.status == PillStatus.TAKEN || old?.status == PillStatus.SKIPPED) return
        if (status == PillStatus.PENDING && old != null) return
        val now = LocalTime.now()
        val answered = status == PillStatus.TAKEN || status == PillStatus.SKIPPED
        val boxes = dosesDue(minutes, date).map { dose ->
            PillBox(dose.id, dose.count, if (answered) answers[dose.id] ?: (status == PillStatus.TAKEN) else null)
        }
        val skipped = boxes.count { it.taken == false }
        val record = PillRecord(date, minutes, status, if (answered) now.hour * 60 + now.minute else null, skipped, boxes.size, boxes)
        if (i >= 0) list[i] = record else list.add(record)
        val from = LocalDate.now().minusDays(HISTORY_DAYS.toLong())
        val array = JSONArray()
        list.filter { it.date.isAfter(from) }.forEach { r ->
            array.put(JSONObject().put("d", r.date.toString()).put("m", r.minutes).put("s", r.status.name).apply {
                r.at?.let { put("at", it) }
                if (r.status == PillStatus.SKIPPED) put("n", r.skipped).put("of", r.total)
                if (r.boxes.isNotEmpty()) put("b", JSONArray().apply {
                    r.boxes.forEach { b -> put(JSONObject().put("id", b.id).put("c", b.count.toDouble()).apply { b.taken?.let { put("t", it) } }) }
                })
            })
        }
        prefs.edit { putString("history", array.toString()) }
        prunePhotos()
    }

    /**
     * Las tomas apuntadas, del día más nuevo al más viejo y por horas. Una que sonó un día
     * anterior y nunca se confirmó cuenta como no confirmada.
     */
    fun history(convertOld: Boolean = true): List<PillRecord> {
        val array = JSONArray(prefs.getString("history", "[]"))
        val today = LocalDate.now()
        return (0 until array.length()).mapNotNull { i ->
            val o = array.getJSONObject(i)
            try {
                val date = LocalDate.parse(o.getString("d"))
                var status = PillStatus.valueOf(o.getString("s"))
                if (convertOld && status == PillStatus.PENDING && date.isBefore(today)) status = PillStatus.MISSED
                val b = o.optJSONArray("b") ?: JSONArray()
                val boxes = (0 until b.length()).map { j ->
                    val x = b.getJSONObject(j)
                    PillBox(x.getString("id"), x.getDouble("c").toFloat(), if (x.has("t")) x.getBoolean("t") else null)
                }
                PillRecord(date, o.getInt("m"), status, if (o.has("at")) o.getInt("at") else null, o.optInt("n"), o.optInt("of"), boxes)
            } catch (e: Exception) {
                null
            }
        }.sortedWith(compareByDescending<PillRecord> { it.date }.thenBy { it.minutes })
    }

    /** Tomas tomadas del todo y tomas en total de los últimos [days] días (sin las que suenan ahora). */
    fun summary(days: Int = 7): Pair<Int, Int> {
        val from = LocalDate.now().minusDays(days.toLong())
        val done = history().filter { it.date.isAfter(from) && it.status != PillStatus.PENDING }
        return done.count { it.status == PillStatus.TAKEN } to done.size
    }

    /** Borra las fotos de pastillas quitadas que ya no salen en el historial. */
    private fun prunePhotos() {
        val keep = (doses.map { it.id } + historyPhotoIds()).toSet()
        File(appContext.filesDir, "pills").listFiles()?.forEach { f ->
            if (f.nameWithoutExtension !in keep) {
                f.delete()
                thumbs.remove(f.nameWithoutExtension)
            }
        }
    }

    companion object {
        /** Días que se guardan en el historial. */
        const val HISTORY_DAYS = 30
        private val thumbs = java.util.concurrent.ConcurrentHashMap<String, Bitmap>()

        /** Tras restaurar una copia de seguridad las fotos pueden ser otras. */
        fun forgetThumbs() = thumbs.clear()
    }
}

/**
 * Alarmas de las pastillas. Hay una para la próxima toma; al sonar se programa la siguiente.
 * Mientras no se confirme, el aviso vuelve cada [REPEAT_MINUTES] minutos, y a la hora se
 * apunta como no tomada para que lo vea el cuidador.
 */
object PillAlarms {
    private const val TAG = "PillAlarms"
    const val EXTRA_MINUTES = "minutes"
    const val EXTRA_ATTEMPT = "attempt"
    /** Día de la toma: un aviso que se repite pasada la medianoche sigue siendo del día anterior. */
    const val EXTRA_DATE = "date"
    private const val REPEAT_MINUTES = 15L
    /** Avisos que se dan como mucho (a la hora, y otros tres cada 15 min); luego, "no tomada". */
    private const val SHOWS = 4

    private fun intent(context: Context, minutes: Int, attempt: Int, requestCode: Int, date: LocalDate): PendingIntent =
        PendingIntent.getBroadcast(
            context, requestCode,
            Intent(context, PillAlarmReceiver::class.java)
                .putExtra(EXTRA_MINUTES, minutes)
                .putExtra(EXTRA_ATTEMPT, attempt)
                .putExtra(EXTRA_DATE, date.toEpochDay()),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    /** Programa la próxima toma. Se llama al cambiar las pastillas, al encender y al sonar. */
    fun schedule(context: Context) {
        val store = PillStore(context)
        val alarms = context.getSystemService(AlarmManager::class.java)
        val now = LocalDateTime.now()
        // La próxima hora de los próximos 7 días en que toque alguna (hoy + 7: la misma hora de hoy).
        val next = store.doses.takeIf { store.enabled }?.mapNotNull { dose ->
            (0L..7L).asSequence().map { now.toLocalDate().plusDays(it) }.filter { dose.isOn(it) }
                .map { it.atTime(LocalTime.of(dose.minutes / 60, dose.minutes % 60)) }
                .firstOrNull { it.isAfter(now) }
        }?.minOrNull()
        val main = intent(context, next?.let { it.hour * 60 + it.minute } ?: 0, 0, 0, next?.toLocalDate() ?: now.toLocalDate())
        if (next == null) {
            alarms.cancel(main)
            return
        }
        set(context, next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(), main)
        Log.i(TAG, "Próxima toma: $next")
    }

    private fun set(context: Context, at: Long, pending: PendingIntent) {
        val alarms = context.getSystemService(AlarmManager::class.java)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms()) {
            alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
        } else {
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
        }
    }

    /** Vuelve a avisar dentro de un rato si no se confirma. Cada hora tiene la suya. */
    fun scheduleRepeat(context: Context, minutes: Int, attempt: Int, date: LocalDate) {
        val at = System.currentTimeMillis() + REPEAT_MINUTES * 60_000
        set(context, at, intent(context, minutes, attempt, REPEAT_CODE + minutes, date))
    }

    fun cancelRepeat(context: Context, minutes: Int) {
        context.getSystemService(AlarmManager::class.java).cancel(intent(context, minutes, 0, REPEAT_CODE + minutes, LocalDate.now()))
    }

    /**
     * La persona ha contestado a todas las cajas de esa hora: con el verde (tomada) o con el
     * rojo (no se la toma), caja a caja en [answers] (id → tomada). En los dos casos el aviso deja de sonar.
     */
    fun confirm(context: Context, minutes: Int, answers: Map<String, Boolean> = emptyMap(), date: LocalDate = LocalDate.now()) {
        val store = PillStore(context)
        val first = !store.isTaken(minutes, date)
        val due = store.dosesDue(minutes, date)
        val skipped = answers.count { !it.value }
        val total = answers.size
        store.markTaken(minutes, date)
        store.record(minutes, date, if (skipped > 0) PillStatus.SKIPPED else PillStatus.TAKEN, answers)
        // Se descuentan de la caja las que se ha tomado (una sola vez por toma).
        val low = if (first) store.consume(due.filter { answers[it.id] ?: true }) else emptyList()
        cancelRepeat(context, minutes)
        Remote.publishSoon(context)
        if (skipped > 0) {
            Remote.addEvent(context, "pillsSkipped", mapOf("time" to formatPillTime(minutes), "skipped" to skipped, "total" to total))
        } else {
            Remote.addEvent(context, "pillsTaken", mapOf("time" to formatPillTime(minutes)))
        }
        low.forEach {
            Remote.addEvent(context, "pillsLow", mapOf("time" to formatPillTime(it.minutes), "days" to store.daysLeft(it.box), "box" to it.box))
        }
    }

    internal fun fire(context: Context, minutes: Int, attempt: Int, date: LocalDate = LocalDate.now()) {
        if (attempt == 0) schedule(context)
        val store = PillStore(context)
        if (!store.enabled || store.dosesDue(minutes, date).isEmpty() || store.isTaken(minutes, date)) return
        if (attempt >= SHOWS) {
            if (!store.missedReported(minutes, date)) {
                store.markMissedReported(minutes, date)
                store.record(minutes, date, PillStatus.MISSED)
                Remote.publishSoon(context)
                Remote.addEvent(context, "pillsMissed", mapOf("time" to formatPillTime(minutes)))
            }
            return
        }
        if (attempt == 0) {
            store.record(minutes, date, PillStatus.PENDING)
            Remote.publishSoon(context)
        }
        scheduleRepeat(context, minutes, attempt + 1, date)
        context.startActivity(ReminderActivity.pills(context, minutes, date = date))
    }

    private const val REPEAT_CODE = 10_000
}

class PillAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        PillAlarms.fire(
            context, intent.getIntExtra(PillAlarms.EXTRA_MINUTES, -1), intent.getIntExtra(PillAlarms.EXTRA_ATTEMPT, 0),
            LocalDate.ofEpochDay(intent.getLongExtra(PillAlarms.EXTRA_DATE, LocalDate.now().toEpochDay()))
        )
    }
}
