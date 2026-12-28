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

package com.launcherfacil.app.backup

import android.content.ContentUris
import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.ContactsContract
import android.util.Base64
import android.util.Log
import androidx.core.content.edit
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FieldValue
import com.launcherfacil.app.config.CaregiverSettings
import com.launcherfacil.app.contacts.Contact
import com.launcherfacil.app.contacts.PhotoChange
import com.launcherfacil.app.contacts.contactsWithWhatsApp
import com.launcherfacil.app.contacts.createPerson
import com.launcherfacil.app.contacts.favoritesWithoutPhoto
import com.launcherfacil.app.contacts.findContactByNumber
import com.launcherfacil.app.contacts.loadFavoriteContacts
import com.launcherfacil.app.contacts.loadGoogleAccounts
import com.launcherfacil.app.contacts.setHasWhatsApp
import com.launcherfacil.app.contacts.setStarred
import com.launcherfacil.app.contacts.updatePerson
import com.launcherfacil.app.exercises.Exercise
import com.launcherfacil.app.exercises.ExerciseProgress
import com.launcherfacil.app.kiosk.Kiosk
import com.launcherfacil.app.pills.PillAlarms
import com.launcherfacil.app.pills.PillStore
import com.launcherfacil.app.radio.RadioStations
import com.launcherfacil.app.remote.Remote
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Copia de seguridad de la configuración (2026-12-27): personas (con foto), SOS, pantalla,
 * pastillas, emisoras, ejercicios, casa y periódicos. Sirve para pasar todo a otro móvil si
 * este se rompe o se restablece.
 *
 * Lleva `data` (JSON con los ajustes y las personas) y las fotos aparte, y va por dos caminos:
 * - **un archivo** (.zip) que el cuidador guarda desde el panel ([exportTo] / [importFrom]);
 * - **el Firebase de la familia**, sola, una vez al día si algo ha cambiado ([upload]). Se
 *   guarda en `devices/{uid}/events/backup…`: esos documentos no llevan `at`, así que ninguna
 *   lista de actividad los descarga, y no hay que cambiar las reglas que ya tiene cada familia.
 *   Cada foto es un documento con su huella en el nombre: solo se sube una vez.
 *
 * El PIN no va en la copia (cuatro cifras se adivinan enseguida a partir de lo guardado): el
 * móvil nuevo conserva el suyo. Tampoco el modo quiosco ni la conexión con Firebase.
 */
object Backup {
    private const val TAG = "Backup"
    private const val FORMAT = 1
    private const val PREFS = "backup"
    private const val DAY_MS = 24 * 60 * 60_000L

    /** Un documento de Firestore admite 1 MB y en base64 ocupa un tercio más. */
    private const val MAX_FILE = 600_000
    private const val MAX_ZIP_ENTRY = 5_000_000
    private const val MAX_ZIP_TOTAL = 60_000_000

    /** Ajustes que se copian. Los de "caregiver" salvo los propios de este móvil. */
    private val STORES = listOf("caregiver", "pills", "radio", "exercises")
    private val NOT_COPIED = setOf("pin_hash", "pin_salt", "kiosk_paused", "caregiver_session_until")
    /** Llevan ids de contactos, que cambian de un móvil a otro: van con cada persona. */
    private val CONTACT_KEYS = setOf("sos_contact_id", "locate_contact_ids", "contact_order")

    /** Los únicos archivos que se aceptan al restaurar (nunca una ruta de fuera). */
    private val FILE_NAMES = Regex("portal\\.jpg|(pills|radio)/[A-Za-z0-9-]{1,64}\\.(jpg|png)")
    private val PERSON_PHOTO = Regex("people/[0-9]{1,4}\\.jpg")

    class Data(val json: JSONObject, val files: Map<String, ByteArray>)
    data class Result(val people: Int, val pills: Int)

    private val mutex = Mutex()

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    // --- Hacer la copia ---------------------------------------------------------------------

    suspend fun collect(context: Context): Data = withContext(Dispatchers.IO) {
        val settings = CaregiverSettings(context)
        val files = linkedMapOf<String, ByteArray>()
        val people = JSONArray()
        val whatsApp = contactsWithWhatsApp(context)
        val noPhoto = favoritesWithoutPhoto(context)
        val locate = settings.locateContactIds
        loadFavoriteContacts(context).forEachIndexed { i, p ->
            val photo = if (p.id in noPhoto) null else contactPhoto(context, p.id)
            photo?.let { files["people/$i.jpg"] = it }
            people.put(
                JSONObject().put("name", p.name).put("phone", p.phone).put("whatsapp", p.id in whatsApp)
                    .put("sos", p.id == settings.sosContactId).put("locate", locate?.contains(p.id) ?: true)
                    .put("photo", if (photo != null) "people/$i.jpg" else JSONObject.NULL)
            )
        }
        val stores = JSONObject()
        STORES.forEach { stores.put(it, prefsToJson(context.getSharedPreferences(it, Context.MODE_PRIVATE))) }
        val pills = PillStore(context)
        pills.photoIds().forEach { id -> addFile(files, "pills/$id.jpg", pills.photoFile(id)) }
        File(context.filesDir, "radio").listFiles()?.sortedBy { it.name }?.forEach { addFile(files, "radio/${it.name}", it) }
        addFile(files, "portal.jpg", File(context.filesDir, "portal.jpg"))
        val json = JSONObject()
            .put("format", FORMAT)
            .put("name", Remote.deviceName(context))
            .put("people", people)
            .put("locateAll", locate == null)
            .put("stores", stores)
        Data(json, files)
    }

    private fun addFile(files: MutableMap<String, ByteArray>, name: String, file: File) {
        if (!FILE_NAMES.matches(name) || !file.exists()) return
        val bytes = file.readBytes()
        val small = if (bytes.size <= MAX_FILE) bytes else shrink(BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return)
        files[name] = small
    }

    /** Baja la calidad y luego el tamaño hasta que la foto quepa en un documento. */
    private fun shrink(bitmap: Bitmap): ByteArray {
        var current = bitmap
        while (true) {
            for (quality in listOf(85, 70, 55)) {
                val bytes = ByteArrayOutputStream().also { current.compress(Bitmap.CompressFormat.JPEG, quality, it) }.toByteArray()
                if (bytes.size <= MAX_FILE) return bytes
            }
            current = Bitmap.createScaledBitmap(current, maxOf(1, current.width * 2 / 3), maxOf(1, current.height * 2 / 3), true)
        }
    }

    private fun contactPhoto(context: Context, id: Long): ByteArray? {
        val uri = ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, id)
        val bytes = ContactsContract.Contacts.openContactPhotoInputStream(context.contentResolver, uri, true)
            ?.use { it.readBytes() } ?: return null
        return if (bytes.size <= MAX_FILE) bytes else BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.let(::shrink)
    }

    /** Cada valor con su tipo: {"clave": ["i", 3]}. */
    private fun prefsToJson(prefs: SharedPreferences) = JSONObject().apply {
        prefs.all.toSortedMap().forEach { (key, value) ->
            if (key in NOT_COPIED || key in CONTACT_KEYS) return@forEach
            when (value) {
                is Boolean -> put(key, JSONArray().put("b").put(value))
                is Int -> put(key, JSONArray().put("i").put(value))
                is Long -> put(key, JSONArray().put("l").put(value))
                is Float -> put(key, JSONArray().put("f").put(value.toDouble()))
                is String -> put(key, JSONArray().put("s").put(value))
                is Set<*> -> put(key, JSONArray().put("set").put(JSONArray(value.map { it.toString() }.sorted())))
            }
        }
    }

    // --- Archivo ----------------------------------------------------------------------------

    suspend fun exportTo(context: Context, uri: Uri): Boolean = withContext(Dispatchers.IO) {
        try {
            val data = collect(context)
            val out = context.contentResolver.openOutputStream(uri, "wt") ?: return@withContext false
            ZipOutputStream(out).use { zip ->
                zip.putNextEntry(ZipEntry("data.json"))
                zip.write(data.json.toString().toByteArray())
                data.files.forEach { (name, bytes) ->
                    zip.putNextEntry(ZipEntry(name))
                    zip.write(bytes)
                }
            }
            true
        } catch (e: Exception) {
            Log.w(TAG, "No se pudo guardar la copia", e)
            false
        }
    }

    /** Lee un archivo de copia. Null si no es de LlamaditApp o está dañado. */
    suspend fun read(context: Context, uri: Uri): Data? = withContext(Dispatchers.IO) {
        try {
            context.contentResolver.openInputStream(uri)?.use { readZip(it) }
        } catch (e: Exception) {
            Log.w(TAG, "No se pudo leer la copia", e)
            null
        }
    }

    private fun readZip(input: InputStream): Data? {
        var json: JSONObject? = null
        var total = 0
        val files = linkedMapOf<String, ByteArray>()
        ZipInputStream(input).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                val bytes = readLimited(zip)
                total += bytes.size
                require(total <= MAX_ZIP_TOTAL) { "Archivo demasiado grande" }
                if (entry.name == "data.json") json = JSONObject(String(bytes)) else files[entry.name] = bytes
            }
        }
        return json?.takeIf { it.optInt("format") in 1..FORMAT }?.let { Data(it, files) }
    }

    private fun readLimited(input: InputStream): ByteArray {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(16_384)
        while (true) {
            val n = input.read(buffer)
            if (n < 0) return out.toByteArray()
            out.write(buffer, 0, n)
            require(out.size() <= MAX_ZIP_ENTRY) { "Archivo demasiado grande" }
        }
    }

    // --- Restaurar --------------------------------------------------------------------------

    /**
     * Pone la copia en este móvil. Los ajustes se sustituyen; las personas se añaden (o se
     * les pone la estrella si ya están en la agenda, por su teléfono) y nunca se borra ninguna.
     * Si los ajustes de la copia no se pueden leer, se dejan los que había.
     */
    suspend fun restore(context: Context, data: Data): Result = mutex.withLock {
        withContext(Dispatchers.IO) {
            require(data.json.optInt("format") in 1..FORMAT) { "Copia de una versión más nueva" }
            val people = data.json.getJSONArray("people")
            restoreStores(context, data.json.getJSONObject("stores"))
            data.files.filterKeys { FILE_NAMES.matches(it) }.forEach { (name, bytes) ->
                File(context.filesDir, name).apply { parentFile?.mkdirs() }.writeBytes(bytes)
            }
            PillStore.forgetThumbs()

            val settings = CaregiverSettings(context)
            val account = loadGoogleAccounts(context).firstOrNull()?.name
            val order = mutableListOf<Long>()
            val locate = mutableSetOf<Long>()
            var sos: Long? = null
            for (i in 0 until people.length()) {
                val p = people.getJSONObject(i)
                val photo = p.optString("photo").takeIf { PERSON_PHOTO.matches(it) }?.let { data.files[it] }
                    ?.let { BitmapFactory.decodeByteArray(it, 0, it.size) }
                val id = restorePerson(context, p.getString("name"), p.getString("phone"), photo, account)
                if (id == null) {
                    Log.w(TAG, "No se pudo restaurar una persona")
                    continue
                }
                if (p.optBoolean("whatsapp")) setHasWhatsApp(context, Contact(id, p.getString("name"), p.getString("phone")), true)
                order += id
                if (p.optBoolean("sos")) sos = id
                if (p.optBoolean("locate", true)) locate += id
            }
            settings.contactOrder = order.distinct()
            settings.sosContactId = sos
            settings.locateContactIds = if (data.json.optBoolean("locateAll", true)) null else locate
            if (Remote.deviceName(context).isBlank()) Remote.setDeviceName(context, data.json.optString("name"))

            withContext(Dispatchers.Main) {
                Kiosk.applyMaps(context)
                // Solo se enciende: apagarlo podría cortar la conexión por la que llega la copia.
                if (settings.wifiEnabled) Kiosk.applyWifi(context)
                PillAlarms.schedule(context)
            }
            Log.i(TAG, "Copia restaurada: ${order.size} de ${people.length()} personas")
            Result(order.size, PillStore(context).doses.size)
        }
    }

    private suspend fun restorePerson(context: Context, name: String, phone: String, photo: Bitmap?, account: String?): Long? {
        val known = findContactByNumber(context, phone) ?: return createPerson(context, name, phone, photo, account)
        setStarred(context, known.id, true)
        if (photo != null && known.id in favoritesWithoutPhoto(context)) {
            updatePerson(context, known.id, phone, known.name, phone, PhotoChange.REPLACE, photo)
        }
        return known.id
    }

    private fun restoreStores(context: Context, stores: JSONObject) {
        val wifi = CaregiverSettings(context).wifiEnabled
        val before = STORES.associateWith { context.getSharedPreferences(it, Context.MODE_PRIVATE).all.toMap() }
        try {
            STORES.forEach { store ->
                val json = stores.optJSONObject(store) ?: return@forEach
                val values = json.keys().asSequence().filter { it !in NOT_COPIED && it !in CONTACT_KEYS }
                    .associateWith { fromJson(json.getJSONArray(it)) }
                write(context, store, values)
            }
            if (wifi) CaregiverSettings(context).wifiEnabled = true
            check(context)
        } catch (e: Exception) {
            Log.w(TAG, "Los ajustes de la copia no valen: se dejan los de antes", e)
            before.forEach { (store, values) -> write(context, store, values.filterKeys { it !in NOT_COPIED }) }
            throw IllegalArgumentException("La copia está dañada")
        }
    }

    private fun fromJson(a: JSONArray): Any = when (a.getString(0)) {
        "b" -> a.getBoolean(1)
        "i" -> a.getInt(1)
        "l" -> a.getLong(1)
        "f" -> a.getDouble(1).toFloat()
        "s" -> a.getString(1)
        "set" -> a.getJSONArray(1).let { s -> (0 until s.length()).map { s.getString(it) }.toSet() }
        else -> error("Tipo desconocido")
    }

    /** Sustituye los ajustes, salvo los propios de este móvil (PIN, quiosco). */
    private fun write(context: Context, store: String, values: Map<String, Any?>) {
        val prefs = context.getSharedPreferences(store, Context.MODE_PRIVATE)
        prefs.edit(commit = true) {
            prefs.all.keys.filter { it !in NOT_COPIED }.forEach { remove(it) }
            values.forEach { (key, value) ->
                when (value) {
                    is Boolean -> putBoolean(key, value)
                    is Int -> putInt(key, value)
                    is Long -> putLong(key, value)
                    is Float -> putFloat(key, value)
                    is String -> putString(key, value)
                    is Set<*> -> putStringSet(key, value.map { it.toString() }.toSet())
                }
            }
        }
    }

    /** Lee todos los ajustes: si alguno tuviera un tipo raro, el launcher se cerraría al usarlo. */
    private fun check(context: Context) {
        CaregiverSettings(context).run {
            listOf(
                wifiEnabled, sosIcon, backButton, lowBatteryAlert, lowBatteryPercent, newsPapers, homeLayout,
                housePosition, houseAddress, goHomeAlert, goHomeUpdates, keywords
            )
        }
        PillStore(context).run {
            enabled
            doses.forEach {
                require(it.minutes in 0 until 24 * 60) { "Hora no válida" }
                stock(it.box)
                isLow(it.box)
            }
            history()
            consume(emptyList())
            times.forEach { isTaken(it, java.time.LocalDate.now()); missedReported(it, java.time.LocalDate.now()) }
        }
        RadioStations(context).run { listOf(stations, sleepMinutes) }
        context.getSharedPreferences("radio", Context.MODE_PRIVATE).getInt("volume", 1)
        ExerciseProgress(context).let { p ->
            Exercise.entries.forEach {
                p.isEnabled(it); p.level(it); p.played(it); p.wellDone(it)
                context.getSharedPreferences("exercises", Context.MODE_PRIVATE).getInt("${it.name}_streak", 0)
            }
        }
    }

    // --- Copia en el Firebase de la familia -------------------------------------------------

    /** El cuidador puede apagar la copia automática en el panel. */
    fun isAuto(context: Context) = prefs(context).getBoolean("auto", true)
    fun setAuto(context: Context, on: Boolean) = prefs(context).edit { putBoolean("auto", on) }

    /** Lo que ve la app del cuidador: cuándo fue la última copia (at null = ninguna). */
    fun remoteState(context: Context): Map<String, Any?> = prefs(context).let { p ->
        mapOf(
            "at" to p.getLong("at", 0L).takeIf { it > 0 && isCurrent(context) },
            "people" to p.getInt("people", 0),
            "auto" to isAuto(context)
        )
    }

    fun lastUpload(context: Context): Long? = prefs(context).getLong("at", 0L).takeIf { it > 0 && isCurrent(context) }

    /** Lo apuntado es de la conexión de ahora (al cambiar de proyecto se empieza de cero). */
    private fun isCurrent(context: Context) = Remote.deviceId != null && prefs(context).getString("device", null) == Remote.deviceId

    /** Una vez al día como mucho. Devuelve si ha subido algo. */
    suspend fun uploadIfDue(context: Context, device: DocumentReference): Boolean {
        val p = prefs(context)
        if (!isAuto(context)) return false
        if (isCurrent(context) && System.currentTimeMillis() - p.getLong("checked", 0L) in 0 until DAY_MS) return false
        return upload(context, device)
    }

    suspend fun upload(context: Context, device: DocumentReference): Boolean = mutex.withLock {
        withContext(Dispatchers.IO) {
            val data = collect(context)
            val p = prefs(context)
            val hashes = data.files.mapValues { sha(it.value) }
            data.json.put("files", JSONObject(hashes))
            val text = data.json.toString()
            val hash = sha(text.toByteArray())
            val docs = device.collection("events")
            val known = if (isCurrent(context)) p.getStringSet("files", emptySet()).orEmpty() else emptySet()
            val now = System.currentTimeMillis()
            if (isCurrent(context) && p.getString("hash", null) == hash) {
                p.edit { putLong("checked", now).putLong("at", now) }
                return@withContext true
            }
            // Primero las fotos y al final los ajustes: si se corta a mitad, la copia de antes sigue entera.
            hashes.entries.distinctBy { it.value }.filter { it.value !in known }.forEach { (name, sha) ->
                docs.document("backup_$sha")
                    .set(mapOf("data" to Base64.encodeToString(data.files.getValue(name), Base64.NO_WRAP))).await()
            }
            docs.document("backup").set(mapOf("json" to text, "savedAt" to FieldValue.serverTimestamp())).await()
            val wanted = hashes.values.toSet()
            p.edit {
                putString("device", Remote.deviceId)
                putString("hash", hash)
                putStringSet("files", wanted)
                putLong("checked", now)
                putLong("at", now)
                putInt("people", data.json.getJSONArray("people").length())
            }
            (known - wanted).forEach { docs.document("backup_$it").delete().await() }
            Log.i(TAG, "Copia subida: ${(wanted - known).size} fotos nuevas de ${wanted.size}, ${text.length} letras")
            true
        }
    }

    // --- Restaurar a distancia: el cuidador reenvía la copia por partes ----------------------

    private fun incoming(context: Context) = File(context.cacheDir, "restore")
    private val SHA = Regex("[0-9a-f]{64}")

    /** Una foto de la copia. Se guarda hasta que llegue [restoreRemote]. */
    suspend fun receiveFile(context: Context, sha: String, base64: String) = withContext(Dispatchers.IO) {
        require(SHA.matches(sha)) { "Nombre no válido" }
        val bytes = Base64.decode(base64, Base64.DEFAULT)
        require(sha(bytes) == sha) { "La foto ha llegado dañada" }
        File(incoming(context).apply { mkdirs() }, sha).writeBytes(bytes)
    }

    suspend fun restoreRemote(context: Context, text: String): Result {
        val json = JSONObject(text)
        val files = withContext(Dispatchers.IO) {
            val names = json.optJSONObject("files") ?: JSONObject()
            names.keys().asSequence().associateWith { name ->
                val sha = names.getString(name)
                require(SHA.matches(sha)) { "Nombre no válido" }
                File(incoming(context), sha).takeIf { it.exists() }?.readBytes() ?: error("Falta una foto de la copia")
            }
        }
        val result = restore(context, Data(json, files))
        incoming(context).deleteRecursively()
        return result
    }

    private fun sha(bytes: ByteArray) =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
}
