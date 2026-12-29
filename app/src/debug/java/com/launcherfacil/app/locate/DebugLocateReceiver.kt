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

package com.launcherfacil.app.locate

import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.IBinder
import android.util.Log
import androidx.core.app.ServiceCompat
import com.launcherfacil.app.sos.currentLocation
import com.launcherfacil.app.sos.startLocationForeground
import com.launcherfacil.app.sos.withBattery
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Solo en debug: busca la posición igual que al pedirla por SMS y escribe en el registro la
 * respuesta (sin las coordenadas), sin enviar nada a nadie.
 * adb shell am broadcast -a com.launcherfacil.app.DEBUG_LOCATE -p com.launcherfacil.app
 */
class DebugLocateReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        context.startForegroundService(Intent(context, DebugLocateService::class.java))
    }
}

class DebugLocateService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val foreground = startLocationForeground(99, "debug")
        CoroutineScope(Dispatchers.Main).launch {
            val location = currentLocation(this@DebugLocateService)
            val text = withBattery(this@DebugLocateService, locateReply(this@DebugLocateService, location))
            Log.i("DebugLocate", "foreground=$foreground " + text.replace(Regex("q=[-0-9.,]+"), "q=…"))
            ServiceCompat.stopForeground(this@DebugLocateService, ServiceCompat.STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
        return START_NOT_STICKY
    }
}
