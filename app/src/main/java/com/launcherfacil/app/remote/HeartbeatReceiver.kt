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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Publica el estado cada hora también con el móvil en reposo (de noche la espera de [Remote]
 * se para con la CPU). Sin esto, el aviso de "sin señales" del cuidador saltaría cada mañana.
 */
class HeartbeatReceiver : BroadcastReceiver() {
    companion object {
        private const val EVERY_MS = 60 * 60_000L

        fun schedule(context: Context) {
            val pending = PendingIntent.getBroadcast(
                context, 0, Intent(context, HeartbeatReceiver::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            context.getSystemService(AlarmManager::class.java)
                .setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, SystemClock.elapsedRealtime() + EVERY_MS, pending)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext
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
