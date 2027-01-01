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

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.LuminanceSource
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.launcherfacil.app.gohome.decodeScaled
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Lee el código QR de una foto de la galería (la captura que manda un cuidador que no está
 * al lado). Con el código delante se lee en directo: [QrAnalyzer].
 * Se prueba a varios tamaños porque una foto de una pantalla puede salir grande y movida.
 */
suspend fun readQr(context: Context, uri: Uri): String? = withContext(Dispatchers.Default) {
    for (side in intArrayOf(1600, 1000, 2400)) {
        val bitmap = runCatching { decodeScaled(context, uri, side) }.getOrNull() ?: continue
        decodeQr(bitmap)?.let { return@withContext it }
    }
    null
}

private fun decodeQr(bitmap: Bitmap): String? {
    val pixels = IntArray(bitmap.width * bitmap.height)
    bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
    val source = RGBLuminanceSource(bitmap.width, bitmap.height, pixels)
    val reader = qrReader()
    return reader.read(source) ?: reader.read(source.invert())
        ?: null.also { Log.d("QrReader", "Sin QR a ${bitmap.width}px") }
}

private fun qrReader() = MultiFormatReader().apply {
    setHints(
        mapOf(
            DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE),
            DecodeHintType.TRY_HARDER to true
        )
    )
}

private fun MultiFormatReader.read(source: LuminanceSource): String? = try {
    decodeWithState(BinaryBitmap(HybridBinarizer(source))).text
} catch (e: Exception) {
    null
} finally {
    reset()
}

/**
 * Busca un código QR en cada imagen de la cámara y avisa con su texto ([onCode], en el hilo
 * de análisis). Solo usa el brillo (plano Y): el color no hace falta. El QR se lee igual
 * girado, así que no importa la orientación del sensor.
 */
class QrAnalyzer(private val onCode: (String) -> Unit) : ImageAnalysis.Analyzer {
    private val reader = qrReader()

    override fun analyze(image: ImageProxy) = image.use {
        val plane = it.planes[0]
        val buffer = plane.buffer.apply { rewind() }
        // La última fila puede venir sin el relleno: se completa hasta el tamaño entero.
        val bytes = ByteArray(plane.rowStride * it.height)
        buffer.get(bytes, 0, minOf(buffer.remaining(), bytes.size))
        val source = PlanarYUVLuminanceSource(bytes, plane.rowStride, it.height, 0, 0, it.width, it.height, false)
        reader.read(source)?.let(onCode)
        Unit
    }
}
