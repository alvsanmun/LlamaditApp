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

package com.launcherfacil.app.kiosk

import android.app.Activity
import android.app.admin.DevicePolicyManager
import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import com.launcherfacil.app.MainActivity

/*
 * Instalación con el código QR de Android (pantalla de bienvenida de un móvil recién
 * restablecido: tocar 6 veces → escanear). Android descarga el APK, lo instala y lo hace
 * Device Owner sin ordenador. Desde Android 12 exige estas dos pantallas (invisibles).
 * El quiosco no se aplica hasta que termina el asistente de bienvenida: si no, apagaría
 * el Wi-Fi y abriría el launcher en mitad de la configuración.
 */

private const val TAG = "Provisioning"

/** Android pregunta qué tipo de gestión queremos: el móvil entero (Device Owner). */
class GetProvisioningModeActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setResult(
            RESULT_OK,
            Intent().putExtra(
                DevicePolicyManager.EXTRA_PROVISIONING_MODE,
                DevicePolicyManager.PROVISIONING_MODE_FULLY_MANAGED_DEVICE
            )
        )
        finish()
    }
}

/** Ya somos Device Owner y el asistente sigue: se deja preparado el quiosco para cuando acabe. */
class PolicyComplianceActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Log.i(TAG, "Instalación por QR: Device Owner = ${Kiosk.isDeviceOwner(this)}")
        SetupWatcher.waitForSetup(this)
        setResult(RESULT_OK)
        finish()
    }
}

/**
 * Android avisa de que la instalación ha terminado (en el QR, al acabar el asistente de
 * bienvenida). Llega a la vez que el aviso de AdminReceiver.onProfileProvisioningComplete.
 */
class ProvisioningSuccessfulActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        SetupWatcher.finishSetup(this)
        finish()
    }
}

/**
 * Espera a que termine el asistente de bienvenida y entonces aplica el quiosco y abre el
 * launcher (un Device Owner puede abrir pantallas desde segundo plano). Lo que lo dispara,
 * lo primero que llegue:
 * - el aviso de Android de que la instalación ha terminado (onProfileProvisioningComplete
 *   o ProvisioningSuccessfulActivity), que llega al acabar el asistente;
 * - un observador del ajuste "user_setup_complete", mientras siga viva la app;
 * - al encender el móvil (BootReceiver), si se reinició antes;
 * - una tarea programada, como último recurso: Android la frena mucho en una app que
 *   aún no se ha abierto nunca (probado en el emulador: no llegaba a ejecutarse).
 */
class SetupWatcher : JobService() {
    companion object {
        private const val JOB_ID = 4711
        private const val DELAY_MS = 5_000L
        private const val PREFS = "provisioning"
        private const val KEY_PENDING = "pendingSetup"
        private var observer: ContentObserver? = null

        fun isSetupComplete(context: Context): Boolean =
            Settings.Secure.getInt(context.contentResolver, "user_setup_complete", 0) == 1

        /** Hay un quiosco por aplicar al terminar el asistente (instalación por QR). */
        fun isPending(context: Context): Boolean =
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_PENDING, false)

        /** Instalado durante el asistente: se prepara todo para cuando acabe. */
        fun waitForSetup(context: Context) {
            val app = context.applicationContext
            app.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_PENDING, true).apply()
            if (isSetupComplete(app)) {
                finishSetup(app)
                return
            }
            if (observer == null) {
                observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
                    override fun onChange(selfChange: Boolean) {
                        if (isSetupComplete(app)) finishSetup(app)
                    }
                }.also {
                    app.contentResolver.registerContentObserver(Settings.Secure.getUriFor("user_setup_complete"), false, it)
                }
            }
            schedule(app)
        }

        /** El asistente ha terminado: quiosco y launcher (una sola vez). */
        @Synchronized
        fun finishSetup(context: Context) {
            val app = context.applicationContext
            if (!Kiosk.isDeviceOwner(app)) return
            if (!isSetupComplete(app)) {
                waitForSetup(app)
                return
            }
            observer?.let { app.contentResolver.unregisterContentObserver(it) }
            observer = null
            app.getSystemService(JobScheduler::class.java).cancel(JOB_ID)
            if (!isPending(app)) return
            app.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_PENDING, false).apply()
            Log.i(TAG, "Asistente terminado: se aplica el quiosco")
            try {
                Kiosk.configure(app)
                app.startActivity(Intent(app, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            } catch (e: Exception) {
                Log.e(TAG, "No se pudo aplicar el quiosco tras la instalación por QR", e)
            }
        }

        private fun schedule(context: Context) {
            val job = JobInfo.Builder(JOB_ID, ComponentName(context, SetupWatcher::class.java))
                .setMinimumLatency(DELAY_MS)
                .setPersisted(true)
                .build()
            context.getSystemService(JobScheduler::class.java).schedule(job)
        }
    }

    override fun onStartJob(params: JobParameters): Boolean {
        if (Kiosk.isDeviceOwner(this)) {
            if (isSetupComplete(this)) finishSetup(this) else schedule(this)
        }
        return false
    }

    override fun onStopJob(params: JobParameters): Boolean = true
}
