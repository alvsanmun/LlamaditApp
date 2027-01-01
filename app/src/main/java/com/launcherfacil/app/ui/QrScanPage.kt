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

import android.Manifest
import android.content.pm.PackageManager
import android.util.Log
import android.util.Size
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.launcherfacil.app.R
import com.launcherfacil.app.remote.QrAnalyzer
import com.launcherfacil.app.remote.Remote
import java.util.concurrent.Executors

private const val TAG = "QrScan"

/**
 * Lee en directo el código QR del cuidador: en cuanto la cámara lo ve, llama a [onCode] (una
 * sola vez), sin hacer ninguna foto. Es de la propia app, así que no hay que salir del quiosco.
 */
@Composable
internal fun QrScanPage(onBack: () -> Unit, onCode: (String) -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptics = LocalHapticFeedback.current
    val found by rememberUpdatedState(onCode)

    fun allowed() = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
    var hasPermission by remember { mutableStateOf(allowed()) }
    var failed by remember { mutableStateOf(false) }
    var otherCode by remember { mutableStateOf(false) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        hasPermission = it
        failed = !it
    }
    LaunchedEffect(Unit) { if (!hasPermission) permission.launch(Manifest.permission.CAMERA) }
    BackHandler(onBack = onBack)

    val preview = remember {
        PreviewView(context).apply { implementationMode = PreviewView.ImplementationMode.COMPATIBLE }
    }

    DisposableEffect(hasPermission, lifecycleOwner) {
        val main = ContextCompat.getMainExecutor(context)
        val worker = Executors.newSingleThreadExecutor()
        var active = true
        val future = ProcessCameraProvider.getInstance(context)
        if (hasPermission) {
            future.addListener({
                if (!active) return@addListener
                try {
                    val provider = future.get()
                    val selector = if (provider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA)) {
                        CameraSelector.DEFAULT_BACK_CAMERA
                    } else {
                        CameraSelector.DEFAULT_FRONT_CAMERA
                    }
                    // Con los 640x480 de serie, un código con tantos datos cuesta leerlo.
                    val resolution = ResolutionSelector.Builder().setResolutionStrategy(
                        ResolutionStrategy(Size(1280, 720), ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER)
                    ).build()
                    val analysis = ImageAnalysis.Builder().setResolutionSelector(resolution).build()
                    analysis.setAnalyzer(worker, QrAnalyzer { text ->
                        main.execute {
                            when {
                                !active -> Unit
                                Remote.isInvite(text) -> {
                                    active = false
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    found(text)
                                }
                                else -> otherCode = true
                            }
                        }
                    })
                    val previewUseCase = Preview.Builder().build().also { it.surfaceProvider = preview.surfaceProvider }
                    provider.unbindAll()
                    provider.bindToLifecycle(lifecycleOwner, selector, previewUseCase, analysis)
                } catch (e: Exception) {
                    Log.e(TAG, "No se pudo abrir la cámara", e)
                    failed = true
                }
            }, main)
        }
        onDispose {
            active = false
            future.addListener({
                // Primero se apaga la cámara: aún puede mandar alguna imagen.
                runCatching { future.get().unbindAll() }
                worker.shutdown()
            }, main)
        }
    }

    CgPage(stringResource(R.string.cg_remote_scan_camera), R.drawable.ic_chevron_left, onBack) {
        if (failed) {
            CgWarning(stringResource(R.string.cg_remote_scan_no_camera))
            return@CgPage
        }
        CgHint(stringResource(R.string.cg_remote_scan_aim), color = CgInk)
        Box(
            Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(24.dp)).background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            if (hasPermission) AndroidView(factory = { preview }, modifier = Modifier.fillMaxSize())
            // Marco para colocar el código; se lee igual si no encaja del todo.
            Box(Modifier.fillMaxSize(0.75f).border(4.dp, Color.White, RoundedCornerShape(20.dp)))
        }
        if (otherCode) CgWarning(stringResource(R.string.cg_remote_scan_other))
    }
}
