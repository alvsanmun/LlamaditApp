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
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import kotlin.concurrent.thread

/**
 * Cada pocas horas, aunque la app no esté abierta, mira si hay una versión nueva de la app
 * del cuidador y, si la hay, lo avisa con una notificación (una vez por versión). Al tocarla
 * se abre la app, que pregunta si se instala. Nunca instala nada sola.
 */
class UpdateCheckJob : JobService() {
    companion object {
        private const val JOB_ID = 2001
        private const val EVERY_MS = 6 * 60 * 60 * 1000L
        private const val CHANNEL = "updates"
        private const val NOTIFICATION_ID = 1
        private const val PREFS = "updates"
        private const val KEY_NOTIFIED = "notifiedVersion"
        const val EXTRA_UPDATE = "com.launcherfacil.cuidador.UPDATE"

        /** Se programa al abrir la app (si ya está programada, no cambia nada). */
        fun schedule(context: Context) {
            if (!AppUpdater.isConfigured) return
            val scheduler = context.getSystemService(JobScheduler::class.java)
            if (scheduler.getPendingJob(JOB_ID) != null) return
            val job = JobInfo.Builder(JOB_ID, ComponentName(context, UpdateCheckJob::class.java))
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                .setPeriodic(EVERY_MS)
                .setPersisted(true)
                .build()
            // Nunca debe impedir que se abra la app.
            runCatching { scheduler.schedule(job) }.onFailure { Log.w("UpdateCheckJob", "No se pudo programar", it) }
        }

        fun cancelNotification(context: Context) =
            context.getSystemService(NotificationManager::class.java).cancel(NOTIFICATION_ID)
    }

    override fun attachBaseContext(base: Context) = super.attachBaseContext(Lang.wrap(base))

    override fun onStartJob(params: JobParameters): Boolean {
        thread(name = "UpdateCheckJob") {
            try {
                val release = AppUpdater.fetchNewer(this)
                val prefs = getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                if (release != null && prefs.getLong(KEY_NOTIFIED, -1) != release.versionCode) {
                    if (notify(release)) prefs.edit().putLong(KEY_NOTIFIED, release.versionCode).apply()
                }
            } catch (e: Exception) {
                Log.w("UpdateCheckJob", "No se pudo comprobar: ${e.message}")
            }
            jobFinished(params, false)
        }
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean = true

    private fun notify(release: AppUpdater.Release): Boolean {
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return false
        val manager = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26) {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL, getString(R.string.app_update_channel), NotificationManager.IMPORTANCE_DEFAULT)
            )
        }
        val open = Intent(this, MainActivity::class.java)
            .putExtra(EXTRA_UPDATE, true)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        val tap = PendingIntent.getActivity(this, 0, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        @Suppress("DEPRECATION")
        val builder = if (Build.VERSION.SDK_INT >= 26) android.app.Notification.Builder(this, CHANNEL)
        else android.app.Notification.Builder(this)
        val notification = builder
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(getString(R.string.app_update_title))
            .setContentText(getString(R.string.app_update_notification, release.versionName))
            .setContentIntent(tap)
            .setAutoCancel(true)
            .build()
        manager.notify(NOTIFICATION_ID, notification)
        return true
    }
}
