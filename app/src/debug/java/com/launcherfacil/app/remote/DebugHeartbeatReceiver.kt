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
import android.os.SystemClock
import android.util.Log

/**
 * Solo en debug: adelanta la señal de cada hora y pone a la vez una alarma no exacta, para
 * comparar si el móvil las aplaza con la pantalla apagada.
 * adb shell am broadcast -a com.launcherfacil.app.DEBUG_HEARTBEAT -p com.launcherfacil.app --ei minutes 4
 */
class DebugHeartbeatReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.getBooleanExtra("inexact", false)) {
            Log.i("Heartbeat", "Alarma NO exacta (comparación)")
            return
        }
        val delay = intent.getIntExtra("minutes", 4) * 60_000L
        HeartbeatReceiver.schedule(context, delay)
        context.getSystemService(AlarmManager::class.java).setAndAllowWhileIdle(
            AlarmManager.ELAPSED_REALTIME_WAKEUP, SystemClock.elapsedRealtime() + delay,
            PendingIntent.getBroadcast(
                context, 77, Intent(context, DebugHeartbeatReceiver::class.java).putExtra("inexact", true),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        )
        Log.i("Heartbeat", "Las dos dentro de ${delay / 60_000} min")
    }
}
