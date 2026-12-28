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

package com.launcherfacil.app.ui

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.launcherfacil.app.R
import com.launcherfacil.app.backup.Backup
import com.launcherfacil.app.kiosk.Kiosk
import com.launcherfacil.app.remote.Remote
import com.launcherfacil.app.remote.RemoteCommands
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.time.LocalDate
import java.util.Date

private fun formatDate(time: Long): String =
    DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(time))

/** Resumen de la portada para el apartado "Copia de seguridad". */
@Composable
internal fun backupSummary(context: Context): String =
    Backup.lastUpload(context)?.let { stringResource(R.string.backup_last, formatDate(it)) } ?: stringResource(R.string.backup_sub)

/**
 * Copia de seguridad: en un archivo que guarda el cuidador (y que se restaura desde aquí) o,
 * con la gestión a distancia, sola cada día en el proyecto de la familia (esa se restaura
 * desde la app del cuidador).
 */
@Composable
internal fun BackupPage(onBack: () -> Unit) {
    val context = LocalContext.current
    val activity = context as Activity
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var version by remember { mutableIntStateOf(0) }
    // Resultado: texto y si es un aviso.
    var message by remember { mutableStateOf<Pair<String, Boolean>?>(null) }
    var toRestore by remember { mutableStateOf<Backup.Data?>(null) }
    var auto by remember { mutableStateOf(Backup.isAuto(context)) }
    val last = remember(version) { Backup.lastUpload(context) }

    fun run(block: suspend () -> Pair<String, Boolean>?) = scope.launch {
        busy = true
        message = null
        message = block()
        busy = false
        version++
    }

    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri: Uri? ->
        if (uri != null) run {
            if (Backup.exportTo(context, uri)) context.getString(R.string.backup_saved) to false
            else context.getString(R.string.backup_failed) to true
        }
    }
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) run {
            val data = Backup.read(context, uri)
            toRestore = data
            if (data == null) context.getString(R.string.backup_invalid) to true else null
        }
    }
    // El selector de archivos es otra app: se sale un momento del quiosco.
    fun pick(launch: () -> Unit) {
        Kiosk.unlock(activity)
        try {
            launch()
        } catch (e: ActivityNotFoundException) {
            message = context.getString(R.string.backup_failed) to true
        }
    }

    CgPage(stringResource(R.string.cg_backup), R.drawable.ic_chevron_left, onBack) {
        CgHint(stringResource(R.string.backup_hint))
        if (busy) CgHint(stringResource(R.string.backup_working), color = CgInk)
        message?.let { (text, warn) ->
            Text(text, color = if (warn) CgWarn else Color(0xFF2E7D32), fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
        }

        CgLabel(stringResource(R.string.backup_file_title))
        CgCard {
            CgHint(stringResource(R.string.backup_file_hint))
            if (!busy) {
                ActionButton(stringResource(R.string.backup_save), { pick { save.launch("LlamaditApp-${LocalDate.now()}.zip") } }, color = CgAccent)
                ActionButton(stringResource(R.string.backup_restore), { pick { open.launch(arrayOf("application/zip", "application/octet-stream")) } })
            }
            CgWarning(stringResource(R.string.backup_file_warn))
        }

        CgLabel(stringResource(R.string.cg_remote))
        CgCard {
            if (!Remote.isEnabled(context)) {
                CgHint(stringResource(R.string.backup_remote_off))
                return@CgCard
            }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(
                    stringResource(R.string.backup_auto),
                    color = CgInk, fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f)
                )
                Switch(checked = auto, onCheckedChange = {
                    auto = it
                    Backup.setAuto(context, it)
                })
            }
            CgHint(if (last != null) stringResource(R.string.backup_last, formatDate(last)) else stringResource(R.string.backup_none))
            CgHint(stringResource(R.string.backup_remote_hint))
            if (!busy) ActionButton(stringResource(R.string.backup_now), {
                run {
                    if (Remote.backup(context, force = true)) context.getString(R.string.backup_done) to false
                    else context.getString(R.string.backup_no_connection) to true
                }
            })
        }
    }

    toRestore?.let { data ->
        AlertDialog(
            onDismissRequest = { toRestore = null },
            text = { Text(stringResource(R.string.backup_confirm, data.json.optJSONArray("people")?.length() ?: 0)) },
            confirmButton = {
                TextButton(onClick = {
                    toRestore = null
                    run {
                        try {
                            val result = Backup.restore(context, data)
                            RemoteCommands.settingsChanged()
                            Remote.publishSoon(context)
                            context.getString(R.string.backup_restored, result.people, result.pills) to false
                        } catch (e: Exception) {
                            android.util.Log.w("Backup", "No se pudo restaurar", e)
                            context.getString(R.string.backup_invalid) to true
                        }
                    }
                }) { Text(stringResource(R.string.backup_restore_ok)) }
            },
            dismissButton = { TextButton(onClick = { toRestore = null }) { Text(stringResource(R.string.cancel)) } }
        )
    }
}
