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

package com.launcherfacil.app.alerts

import android.content.Context
import android.provider.CallLog
import android.util.Log
import androidx.core.content.edit
import org.json.JSONObject
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Lo que hace falta para el resumen semanal del cuidador (gestión a distancia): por cada día,
 * el nivel más bajo de la batería y cuántas llamadas perdidas hubo. Se guarda aparte porque
 * las llamadas perdidas se pueden borrar del móvil y no deben desaparecer del resumen.
 */
object WeekStats {
    const val DAYS = 7

    /** [battery] y [missed] son null si ese día aún no se apuntaba. */
    data class Day(val date: LocalDate, val battery: Int?, val missed: Int?)

    private fun prefs(context: Context) = context.applicationContext.getSharedPreferences("week", Context.MODE_PRIVATE)

    private fun read(context: Context): JSONObject = JSONObject(prefs(context).getString("days", "{}")!!)

    @Synchronized
    private fun change(context: Context, block: (JSONObject) -> Boolean) {
        val json = read(context)
        if (!block(json)) return
        val from = LocalDate.now().minusDays(DAYS.toLong())
        json.keys().asSequence().toList().filter { LocalDate.parse(it).isBefore(from) }.forEach { json.remove(it) }
        prefs(context).edit { putString("days", json.toString()) }
    }

    private fun JSONObject.day(date: LocalDate): JSONObject =
        optJSONObject(date.toString()) ?: JSONObject().also { put(date.toString(), it) }

    fun onBattery(context: Context, percent: Int) {
        if (percent < 0) return
        change(context) { json ->
            val day = json.day(LocalDate.now())
            if (day.optInt("b", 101) <= percent) false else true.also { day.put("b", percent) }
        }
    }

    /** Cuenta las perdidas que hay ahora en el registro. Nunca baja lo ya contado. */
    fun countMissedCalls(context: Context) {
        val zone = ZoneId.systemDefault()
        val from = LocalDate.now().minusDays(DAYS - 1L)
        val counts = HashMap<LocalDate, Int>()
        try {
            context.contentResolver.query(
                CallLog.Calls.CONTENT_URI, arrayOf(CallLog.Calls.DATE),
                "${CallLog.Calls.TYPE} = ${CallLog.Calls.MISSED_TYPE} AND ${CallLog.Calls.DATE} >= ?",
                arrayOf(from.atStartOfDay(zone).toInstant().toEpochMilli().toString()), null
            )?.use { c ->
                while (c.moveToNext()) counts.merge(Instant.ofEpochMilli(c.getLong(0)).atZone(zone).toLocalDate(), 1, Int::plus)
            } ?: return
        } catch (e: SecurityException) {
            Log.w("WeekStats", "Sin permiso para leer las llamadas")
            return
        }
        change(context) { json ->
            (0 until DAYS).map { from.plusDays(it.toLong()) }.forEach { date ->
                val day = json.day(date)
                day.put("m", maxOf(day.optInt("m"), counts[date] ?: 0))
            }
            true
        }
    }

    /** Los últimos 7 días, de más antiguo a hoy. */
    fun week(context: Context): List<Day> {
        val json = read(context)
        return (DAYS - 1 downTo 0).map { back ->
            val date = LocalDate.now().minusDays(back.toLong())
            val day = json.optJSONObject(date.toString())
            Day(date, day?.takeIf { it.has("b") }?.getInt("b"), day?.takeIf { it.has("m") }?.getInt("m"))
        }
    }
}
