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

import android.content.Context
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.launcherfacil.app.R
import com.launcherfacil.app.kiosk.Kiosk
import com.launcherfacil.app.update.Updater
import kotlinx.coroutines.launch

/** Resumen para la portada del panel (en ámbar si hay una versión nueva). */
@Composable
internal fun updateSummary(context: Context): Pair<String, Boolean> {
    LaunchedEffect(Unit) { Updater.restore(context) }
    val state by Updater.state.collectAsState()
    val installed = Updater.installedVersionName(context)
    if (!Updater.isConfigured) return installed to false
    return when (val s = state) {
        is Updater.State.Available -> stringResource(R.string.update_sub_available, s.release.versionName) to true
        is Updater.State.Downloading, is Updater.State.Installing -> stringResource(R.string.update_sub_installing) to false
        is Updater.State.Failed -> stringResource(R.string.update_sub_error) to true
        else -> stringResource(R.string.update_sub_ok, installed) to false
    }
}

/**
 * Actualizaciones: versión instalada, si hay una nueva (con sus novedades) y el botón
 * para instalarla. La versión nueva nunca se instala sola: lo decide el cuidador aquí o
 * desde la app o la web del cuidador.
 */
@Composable
internal fun UpdatePage(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state by Updater.state.collectAsState()
    LaunchedEffect(Unit) { Updater.restore(context) }
    val busy = state is Updater.State.Checking || state is Updater.State.Downloading || state is Updater.State.Installing

    CgPage(stringResource(R.string.cg_update), R.drawable.ic_chevron_left, onBack) {
        CgCard {
            Text(
                stringResource(R.string.update_installed, Updater.installedVersionName(context)),
                color = CgInk, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold
            )
            if (!Updater.isConfigured) {
                CgHint(stringResource(R.string.update_not_configured))
                return@CgCard
            }
            when (val s = state) {
                Updater.State.Checking -> CgHint(stringResource(R.string.update_checking))
                Updater.State.UpToDate -> CgHint(stringResource(R.string.update_up_to_date))
                is Updater.State.Available -> {
                    Text(stringResource(R.string.update_available, s.release.versionName), color = CgWarn, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    if (s.release.notes.isNotBlank()) CgHint(s.release.notes)
                }
                is Updater.State.Downloading -> {
                    CgHint(stringResource(R.string.update_downloading, s.release.versionName, s.percent))
                    LinearProgressIndicator(progress = { s.percent / 100f }, modifier = Modifier.fillMaxWidth())
                }
                is Updater.State.Installing -> CgHint(stringResource(R.string.update_installing))
                is Updater.State.Failed -> CgWarning(stringResource(R.string.update_failed, s.message))
                Updater.State.Idle -> Unit
            }
            val available = state as? Updater.State.Available
            if (available != null) {
                ActionButton(stringResource(R.string.update_install), { scope.launch { Updater.startInstall(context) } }, color = VerdeLlamar)
            }
            if (!busy) ActionButton(stringResource(R.string.update_check), { scope.launch { Updater.check(context) } })
        }
        if (Updater.isConfigured) {
            CgHint(
                stringResource(R.string.update_hint) + " " +
                    stringResource(if (Kiosk.isDeviceOwner(context)) R.string.update_hint_owner else R.string.update_hint_not_owner)
            )
        }
    }
}
