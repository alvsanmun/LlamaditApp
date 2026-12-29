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

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.SystemClock
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Publica el estado cada hora también con el móvil en reposo (de noche la espera de [Remote]
 * se para con la CPU). Sin esto, el aviso de "sin señales" del cuidador saltaría cada mañana.
 * Con alarma exacta: Xiaomi (HyperOS) aplaza las que no lo son mientras la pantalla está apagada.
 */
class HeartbeatReceiver : BroadcastReceiver() {
    companion object {
        private const val EVERY_MS = 60 * 60_000L

        fun schedule(context: Context, delayMs: Long = EVERY_MS) {
            val pending = PendingIntent.getBroadcast(
                context, 0, Intent(context, HeartbeatReceiver::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val alarms = context.getSystemService(AlarmManager::class.java)
            val at = SystemClock.elapsedRealtime() + delayMs
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms()) {
                alarms.setExactAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, at, pending)
            } else {
                alarms.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, at, pending)
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext
        Log.i("Heartbeat", "Señal de cada hora")
        if (!Remote.isEnabled(app)) return
        schedule(app)
        Remote.start(app)
        val result = goAsync()
        CoroutineScope(Dispatchers.Main).launch {
            try {
                Remote.publishNow(app)
            } finally {
                result.finish()
            }
        }
    }
}
