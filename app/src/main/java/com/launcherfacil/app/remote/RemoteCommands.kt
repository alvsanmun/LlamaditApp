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

package com.launcherfacil.app.remote

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.location.Location
import android.util.Base64
import android.util.Log
import androidx.core.content.ContextCompat
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.launcherfacil.app.backup.Backup
import com.launcherfacil.app.config.BackButton
import com.launcherfacil.app.config.CaregiverSettings
import com.launcherfacil.app.config.SosIcon
import com.launcherfacil.app.config.decodeHomeLayout
import com.launcherfacil.app.contacts.Contact
import com.launcherfacil.app.contacts.PhotoChange
import com.launcherfacil.app.contacts.contactsWithWhatsApp
import com.launcherfacil.app.contacts.createPerson
import com.launcherfacil.app.contacts.isValidPhone
import com.launcherfacil.app.contacts.loadFavoriteContacts
import com.launcherfacil.app.contacts.loadGoogleAccounts
import com.launcherfacil.app.contacts.setHasWhatsApp
import com.launcherfacil.app.contacts.setStarred
import com.launcherfacil.app.contacts.updatePerson
import com.launcherfacil.app.exercises.Exercise
import com.launcherfacil.app.exercises.ExerciseProgress
import com.launcherfacil.app.exercises.MAX_LEVEL
import com.launcherfacil.app.gohome.positionOf
import com.launcherfacil.app.kiosk.Kiosk
import com.launcherfacil.app.news.PAPERS
import com.launcherfacil.app.pills.ALL_DAYS
import com.launcherfacil.app.pills.PILL_COUNTS
import com.launcherfacil.app.pills.PillAlarms
import com.launcherfacil.app.pills.PillStore
import com.launcherfacil.app.locate.LocateService
import com.launcherfacil.app.radio.RadioStations
import com.launcherfacil.app.radio.SLEEP_OPTIONS
import com.launcherfacil.app.ui.toBatteryState
import com.launcherfacil.app.sos.isOld
import com.launcherfacil.app.update.Updater
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await

/**
 * Órdenes que llegan de la web del cuidador (`devices/{uid}/commands`). Cada una lleva
 * `type`, sus datos en `args`, quién la manda (`by`) y `status` = "pending". Al
 * terminar se pone "done" (con `result` si hace falta) o "error" (con `error`).
 * Se ejecutan de una en una.
 */
internal object RemoteCommands {
    private const val TAG = "RemoteCommands"
    private val mutex = Mutex()

    /** Llevan la copia entera dentro: al acabar se borran sus datos para no ocupar sitio. */
    private val RESTORE_TYPES = setOf("restoreFile", "restoreBackup")
    private val running = mutableSetOf<String>()

    /** Sube cada vez que una orden cambia la configuración, para que las pantallas la relean. */
    private val _settingsVersion = MutableStateFlow(0)
    val settingsVersion: StateFlow<Int> = _settingsVersion

    /** La configuración ha cambiado sin pasar por una orden (copia de seguridad desde el panel). */
    fun settingsChanged() {
        _settingsVersion.value++
    }

    suspend fun run(context: Context, doc: DocumentSnapshot) {
        if (!running.add(doc.id)) return
        mutex.withLock {
            val type = doc.getString("type").orEmpty()
            @Suppress("UNCHECKED_CAST")
            val args = (doc.get("args") as? Map<String, Any?>).orEmpty()
            Log.i(TAG, "Orden $type ${args.keys}")
            try {
                // La ubicación tarda: la termina LocateService.
                if (type == "locate") {
                    ContextCompat.startForegroundService(context, LocateService.remoteIntent(context, doc.reference.path))
                    return@withLock
                }
                val result = execute(context, type, args)
                finish(doc.reference.path, result = result, dropArgs = type in RESTORE_TYPES)
                // Una foto suelta de una copia aún no cambia nada.
                if (type == "restoreFile") return@withLock
                _settingsVersion.value++
                Remote.publishSoon(context)
            } catch (e: Exception) {
                Log.w(TAG, "La orden $type ha fallado", e)
                finish(doc.reference.path, error = e.message ?: e.javaClass.simpleName, dropArgs = type in RESTORE_TYPES)
            } finally {
                running.remove(doc.id)
            }
        }
    }

    /** Marca la orden como hecha (o fallida). */
    fun finish(path: String, result: Map<String, Any?>? = null, error: String? = null, dropArgs: Boolean = false) {
        val data = mutableMapOf<String, Any?>(
            "status" to if (error == null) "done" else "error",
            "doneAt" to FieldValue.serverTimestamp()
        )
        result?.let { data["result"] = it }
        error?.let { data["error"] = it }
        if (dropArgs) data["args"] = FieldValue.delete()
        Remote.db().document(path).update(data)
    }

    /** Resultado de "¿Dónde está?": posición y batería. */
    fun locationResult(context: Context, location: Location?): Map<String, Any?> {
        val battery = context.registerReceiver(null, android.content.IntentFilter(android.content.Intent.ACTION_BATTERY_CHANGED))
            ?.toBatteryState()
        return mapOf(
            "found" to (location != null),
            "lat" to location?.latitude,
            "lng" to location?.longitude,
            "accuracy" to location?.accuracy?.toDouble(),
            "time" to location?.time,
            // No es de ahora: la última que se conocía.
            "old" to location?.isOld,
            "battery" to battery?.percent,
            "charging" to battery?.charging
        )
    }

    private fun Map<String, Any?>.long(key: String): Long =
        (this[key] as? Number)?.toLong() ?: (this[key] as? String)?.toLongOrNull() ?: error("Falta $key")

    private fun Map<String, Any?>.bool(key: String): Boolean = this[key] as? Boolean ?: error("Falta $key")

    private fun Map<String, Any?>.string(key: String): String = this[key] as? String ?: error("Falta $key")

    private fun decodePhoto(base64: String?): Bitmap? = base64?.takeIf { it.isNotBlank() }?.let {
        val bytes = Base64.decode(it.substringAfter(","), Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    }

    private suspend fun person(context: Context, id: Long): Contact =
        loadFavoriteContacts(context).firstOrNull { it.id == id } ?: error("No está en la lista")

    private suspend fun execute(context: Context, type: String, args: Map<String, Any?>): Map<String, Any?>? {
        val settings = CaregiverSettings(context)
        when (type) {
            "ring" -> FindPhone.ring(context)
            "stopRing" -> FindPhone.stop(context)
            "resumeKiosk" -> Kiosk.resumeRemotely(context)
            // Actualizaciones: buscar, e instalar la versión nueva (sigue en segundo plano;
            // el progreso va en el estado del móvil, "update").
            "checkUpdate" -> return when (val s = Updater.check(context)) {
                is Updater.State.Available -> mapOf("available" to s.release.versionName)
                is Updater.State.Failed -> error(s.message)
                else -> mapOf("available" to null)
            }
            "installUpdate" -> {
                check(Updater.startInstall(context)) { "No hay ninguna versión nueva" }
                return mapOf("started" to true)
            }

            // --- Personas ---
            "addPerson" -> {
                val name = args.string("name").trim()
                val phone = args.string("phone").trim()
                require(name.isNotEmpty() && isValidPhone(phone)) { "Nombre o teléfono no válidos" }
                // Por defecto, en la primera cuenta de Google (como el formulario del panel).
                val account = if (args.containsKey("account")) args["account"] as String?
                else loadGoogleAccounts(context).firstOrNull()?.name
                val id = createPerson(context, name, phone, decodePhoto(args["photo"] as? String), account)
                    ?: error("No se pudo crear el contacto")
                if (args["whatsapp"] == true) setHasWhatsApp(context, Contact(id, name, phone), true)
                return mapOf("id" to id)
            }
            "updatePerson" -> {
                val old = person(context, args.long("id"))
                val name = (args["name"] as? String)?.trim() ?: old.name
                val phone = (args["phone"] as? String)?.trim() ?: old.phone
                require(name.isNotEmpty() && isValidPhone(phone)) { "Nombre o teléfono no válidos" }
                val photo = decodePhoto(args["photo"] as? String)
                val change = when {
                    photo != null -> PhotoChange.REPLACE
                    args["removePhoto"] == true -> PhotoChange.REMOVE
                    else -> PhotoChange.KEEP
                }
                check(updatePerson(context, old.id, old.phone, name, phone, change, photo)) { "No se pudo cambiar el contacto" }
                if (phone != old.phone && old.id in contactsWithWhatsApp(context)) {
                    setHasWhatsApp(context, old, false)
                    setHasWhatsApp(context, Contact(old.id, name, phone), true)
                }
            }
            "removePerson" -> check(setStarred(context, args.long("id"), false)) { "No se pudo quitar" }
            "reorder" -> settings.contactOrder = (args["ids"] as List<*>).map { (it as Number).toLong() }
            "setSos" -> settings.sosContactId = person(context, args.long("id")).id
            "setWhatsApp" -> check(setHasWhatsApp(context, person(context, args.long("id")), args.bool("on"))) {
                "No se pudo cambiar (¿teléfono sin prefijo?)"
            }
            "setLocate" -> {
                val id = args.long("id")
                val base = settings.locateContactIds ?: loadFavoriteContacts(context).map { it.id }.toSet()
                settings.locateContactIds = if (args.bool("on")) base + id else base - id
            }
            "setKeywords" -> {
                val words = (args["keywords"] as List<*>).mapNotNull { (it as? String)?.trim() }.filter { it.isNotEmpty() }
                require(words.isNotEmpty()) { "Hace falta al menos una palabra" }
                settings.keywords = words
            }

            // --- Pantalla principal ---
            "setHomeLayout" -> {
                settings.homeLayout = decodeHomeLayout(args.string("layout"))
                Kiosk.applyMaps(context)
            }
            "setBackButton" -> settings.backButton = BackButton.valueOf(args.string("value"))
            "setSosIcon" -> settings.sosIcon = SosIcon.valueOf(args.string("value"))

            // --- Volver a casa ---
            "setHouse" -> {
                val address = args.string("address").trim()
                val position = positionOf(context, address) ?: error("No se encuentra esa dirección")
                settings.housePosition = position
                settings.houseAddress = address
                Kiosk.applyMaps(context)
                return mapOf("lat" to position.first, "lng" to position.second)
            }
            "setGoHome" -> {
                (args["alert"] as? Boolean)?.let { settings.goHomeAlert = it }
                (args["updates"] as? Boolean)?.let { settings.goHomeUpdates = it }
            }

            // --- Ejercicios, radio y conexión ---
            "setExercise" -> {
                val exercise = Exercise.valueOf(args.string("id"))
                val progress = ExerciseProgress(context)
                (args["enabled"] as? Boolean)?.let { progress.setEnabled(exercise, it) }
                (args["level"] as? Number)?.let { progress.setLevel(exercise, it.toInt().coerceIn(1, MAX_LEVEL)) }
            }
            "removeStation" -> RadioStations(context).remove(args.string("uuid"))
            "setRadioSleep" -> {
                val minutes = (args["minutes"] as Number).toInt()
                require(minutes in SLEEP_OPTIONS) { "Tiempo no válido" }
                RadioStations(context).sleepMinutes = minutes
            }
            "setWifi" -> {
                settings.wifiEnabled = args.bool("on")
                Kiosk.applyWifi(context)
            }
            "setName" -> Remote.setDeviceName(context, args.string("name"))
            "setLowBattery" -> {
                (args["on"] as? Boolean)?.let { settings.lowBatteryAlert = it }
                (args["percent"] as? Number)?.let { settings.lowBatteryPercent = it.toInt().coerceIn(5, 90) }
            }
            "setPills" -> {
                PillStore(context).enabled = args.bool("on")
                PillAlarms.schedule(context)
            }
            "addPill", "updatePill" -> {
                val store = PillStore(context)
                val minutes = args.long("minutes").toInt()
                val count = (args["count"] as? Number)?.toFloat() ?: error("Falta count")
                require(minutes in 0 until 24 * 60 && count in PILL_COUNTS) { "Hora o cantidad no válidas" }
                val photo = decodePhoto(args["photo"] as? String)
                // Días, caja y existencias: solo si los manda la web (una antigua no los sabe).
                val days = (args["days"] as? Number)?.toInt()
                require(days == null || days in 1..ALL_DAYS) { "Días no válidos" }
                val box = args["box"] as? String
                require(box == null || store.doses.any { it.box == box } || box == args["id"]) { "Esa caja ya no está" }
                fun saveStock(b: String) {
                    if (args.containsKey("stock")) store.setStock(b, (args["stock"] as? Number)?.toFloat())
                }
                if (type == "addPill") {
                    val dose = store.add(minutes, count, photo, days ?: ALL_DAYS, box)
                    saveStock(dose.box)
                    PillAlarms.schedule(context)
                    return mapOf("id" to dose.id)
                }
                val id = args.string("id")
                require(store.doses.any { it.id == id }) { "Esa pastilla ya no está" }
                store.update(id, minutes, count, photo, days, box)
                saveStock(store.doses.first { it.id == id }.box)
                PillAlarms.schedule(context)
            }
            "removePill" -> {
                PillStore(context).remove(args.string("id"))
                PillAlarms.schedule(context)
            }
            "setNewspapers" -> settings.newsPapers = (args["ids"] as List<*>).map { it.toString() }.filter { id -> PAPERS.any { it.id == id } }
            // --- Copia de seguridad: hacerla ya, o recibir la de otro móvil por partes ---
            "backupNow" -> check(Remote.backup(context, force = true)) { "No se pudo hacer la copia" }
            "restoreFile" -> Backup.receiveFile(context, args.string("sha"), args.string("data"))
            "restoreBackup" -> {
                val r = Backup.restoreRemote(context, args.string("json"))
                return mapOf("people" to r.people, "pills" to r.pills)
            }
            else -> error("Orden desconocida: $type")
        }
        return null
    }
}
