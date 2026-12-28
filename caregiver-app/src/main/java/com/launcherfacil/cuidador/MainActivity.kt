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
import android.annotation.SuppressLint
import android.app.AlertDialog
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.provider.Settings
import android.webkit.JavascriptInterface
import android.webkit.JsPromptResult
import android.webkit.JsResult
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.widget.EditText
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.addCallback
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.webkit.WebViewAssetLoader
import androidx.webkit.WebViewClientCompat
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import org.json.JSONObject
import java.io.File
import kotlin.concurrent.thread

/**
 * App del cuidador: la web de cuidador/ dentro de un WebView. La web se sirve desde los
 * assets con una dirección https propia (WebViewAssetLoader), así funciona como en un
 * navegador (módulos de JavaScript, IndexedDB…) y se conecta directamente al proyecto de
 * Firebase de la familia. Lo nativo es poco: elegir o hacer fotos, compartir el enlace de
 * invitación, abrir los enlaces externos en el navegador, el botón Atrás y las
 * actualizaciones de la propia app (AppUpdater).
 */
class MainActivity : ComponentActivity() {
    private lateinit var web: WebView
    private var fileCallback: ValueCallback<Array<Uri>>? = null
    private var cameraFile: File? = null
    private var cameraUri: Uri? = null

    private val pickFile = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val callback = fileCallback ?: return@registerForActivityResult
        fileCallback = null
        val photo = cameraUri?.takeIf { (cameraFile?.length() ?: 0) > 0 }
        val uris = when {
            result.resultCode != RESULT_OK -> null
            result.data?.data != null -> arrayOf(result.data!!.data!!)
            photo != null -> arrayOf(photo)
            else -> null
        }
        callback.onReceiveValue(uris)
    }

    /** Para avisar de las versiones nuevas con una notificación (Android 13+ lo pregunta). */
    private val askNotifications = registerForActivityResult(ActivityResultContracts.RequestPermission()) { alertsChanged() }

    /** Móvil ("proyecto/id") de la notificación que se ha tocado, hasta que la web lo abra. */
    @Volatile private var deviceToOpen = ""

    /** La pantalla Notificaciones de la web vuelve a leer su estado (permisos, última revisión). */
    private fun alertsChanged(news: Int? = null) =
        web.evaluateJavascript("window.onAlertsChanged && window.onAlertsChanged(${news ?: "null"})", null)

    /** Vuelta de la pantalla de Google donde el cuidador elige la cuenta y da el permiso. */
    private val googleConsent = registerForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        val token = runCatching {
            Identity.getAuthorizationClient(this).getAuthorizationResultFromIntent(result.data).accessToken
        }.getOrNull()
        deliverGoogleToken(token, if (token == null) "cancelled" else null)
    }

    /**
     * "Conectar con Google" (google-setup.js): pide a Android un permiso de la cuenta de Google
     * para crear el proyecto de Firebase de la familia. Dentro de un WebView Google no deja
     * iniciar sesión, por eso lo hace la app.
     */
    private fun requestGoogleToken(scope: String) {
        val request = AuthorizationRequest.builder().setRequestedScopes(listOf(Scope(scope))).build()
        Identity.getAuthorizationClient(this).authorize(request)
            .addOnSuccessListener { r ->
                val pending = r.pendingIntent
                if (r.hasResolution() && pending != null) {
                    googleConsent.launch(IntentSenderRequest.Builder(pending.intentSender).build())
                } else {
                    deliverGoogleToken(r.accessToken, if (r.accessToken == null) "auth" else null)
                }
            }
            .addOnFailureListener { deliverGoogleToken(null, it.message ?: "auth") }
    }

    private fun deliverGoogleToken(token: String?, error: String?) {
        val t = token?.let { JSONObject.quote(it) } ?: "null"
        val e = error?.let { JSONObject.quote(it) } ?: "null"
        web.evaluateJavascript("window.onGoogleToken && window.onGoogleToken($t, $e)", null)
    }

    override fun attachBaseContext(base: Context) = super.attachBaseContext(Lang.wrap(base))

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        // Barras del color del fondo de la web, con iconos oscuros.
        val background = getColor(R.color.background)
        enableEdgeToEdge(SystemBarStyle.light(background, background), SystemBarStyle.light(background, background))
        super.onCreate(savedInstanceState)
        web = WebView(this)
        // La web no sabe de las barras del sistema ni del teclado: se le deja el hueco con un
        // marco alrededor (el relleno del propio WebView no aparta su contenido).
        val frame = FrameLayout(this).apply {
            setBackgroundColor(background)
            addView(web, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        }
        setContentView(frame)
        ViewCompat.setOnApplyWindowInsetsListener(frame) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            WindowInsetsCompat.CONSUMED
        }
        web.setBackgroundColor(background)

        val loader = WebViewAssetLoader.Builder()
            .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(this))
            .build()
        web.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            allowFileAccess = false
            allowContentAccess = true
        }
        web.webViewClient = object : WebViewClientCompat() {
            override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? =
                loader.shouldInterceptRequest(request.url)

            // Google Maps, la guía…: en el navegador o en su app.
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                if (request.url.host == WebViewAssetLoader.DEFAULT_DOMAIN) return false
                openExternal(request.url)
                return true
            }
        }
        web.webChromeClient = object : WebChromeClient() {
            // Avisos y confirmaciones de la web sin el título "La página … dice:".
            override fun onJsAlert(view: WebView, url: String, message: String, result: JsResult): Boolean {
                AlertDialog.Builder(this@MainActivity)
                    .setMessage(message)
                    .setPositiveButton(android.R.string.ok) { _, _ -> result.confirm() }
                    .setOnCancelListener { result.cancel() }
                    .show()
                return true
            }

            override fun onJsConfirm(view: WebView, url: String, message: String, result: JsResult): Boolean {
                AlertDialog.Builder(this@MainActivity)
                    .setMessage(message)
                    .setPositiveButton(android.R.string.ok) { _, _ -> result.confirm() }
                    .setNegativeButton(android.R.string.cancel) { _, _ -> result.cancel() }
                    .setOnCancelListener { result.cancel() }
                    .show()
                return true
            }

            override fun onJsPrompt(
                view: WebView,
                url: String,
                message: String,
                defaultValue: String?,
                result: JsPromptResult
            ): Boolean {
                val input = EditText(this@MainActivity).apply { setText(defaultValue) }
                AlertDialog.Builder(this@MainActivity)
                    .setMessage(message)
                    .setView(input)
                    .setPositiveButton(android.R.string.ok) { _, _ -> result.confirm(input.text.toString()) }
                    .setNegativeButton(android.R.string.cancel) { _, _ -> result.cancel() }
                    .setOnCancelListener { result.cancel() }
                    .show()
                return true
            }

            override fun onShowFileChooser(
                view: WebView,
                callback: ValueCallback<Array<Uri>>,
                params: FileChooserParams
            ): Boolean {
                fileCallback?.onReceiveValue(null)
                fileCallback = callback
                return choosePhoto(params)
            }
        }
        web.addJavascriptInterface(Bridge(), "LlamaditApp")

        onBackPressedDispatcher.addCallback(this) {
            web.evaluateJavascript("window.appBack ? window.appBack() : false") { handled ->
                if (handled != "true") finish()
            }
        }

        if (savedInstanceState != null) web.restoreState(savedInstanceState)
        else web.loadUrl("https://${WebViewAssetLoader.DEFAULT_DOMAIN}/assets/cuidador/index.html")

        // La portada de la web enseña si hay una versión nueva de esta app.
        AppUpdater.onChanged = { web.evaluateJavascript("window.onAppUpdate && window.onAppUpdate()", null) }
        UpdateCheckJob.schedule(this)
        Alerts.schedule(this)
        // Solo la primera vez: al girar o recrear la pantalla no se vuelve a abrir.
        if (savedInstanceState == null) deviceToOpen = intent.getStringExtra(Alerts.EXTRA_DEVICE).orEmpty()
        if (Build.VERSION.SDK_INT >= 33 && savedInstanceState == null &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED &&
            !getPreferences(MODE_PRIVATE).getBoolean("askedNotifications", false)
        ) {
            getPreferences(MODE_PRIVATE).edit().putBoolean("askedNotifications", true).apply()
            askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        if (intent.getBooleanExtra(UpdateCheckJob.EXTRA_UPDATE, false)) openedFromNotification()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.getStringExtra(Alerts.EXTRA_DEVICE)?.let {
            deviceToOpen = it
            web.evaluateJavascript("window.onOpenDevice && window.onOpenDevice()", null)
        }
        if (intent.getBooleanExtra(UpdateCheckJob.EXTRA_UPDATE, false)) openedFromNotification()
    }

    /** Se ha tocado la notificación de versión nueva: se pregunta ya si se instala. */
    private fun openedFromNotification() {
        intent.removeExtra(UpdateCheckJob.EXTRA_UPDATE)
        UpdateCheckJob.cancelNotification(this)
        AppUpdater.checkOnStart(this, force = true)
    }

    override fun onResume() {
        super.onResume()
        AppUpdater.onResume(this)
        // Al abrir o volver a la app (como mucho cada hora).
        AppUpdater.checkOnStart(this)
        alertsChanged()
    }

    override fun onDestroy() {
        AppUpdater.onChanged = null
        super.onDestroy()
    }

    override fun onPause() {
        super.onPause()
        AppUpdater.onPause()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        web.saveState(outState)
    }

    /** Galería o cámara, en el mismo selector. */
    private fun choosePhoto(params: WebChromeClient.FileChooserParams): Boolean {
        val file = File(cacheDir, "camera/photo.jpg").apply {
            parentFile?.mkdirs()
            delete()
        }
        cameraFile = file
        val uri = FileProvider.getUriForFile(this, "$packageName.files", file)
        cameraUri = uri
        val camera = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
            .putExtra(MediaStore.EXTRA_OUTPUT, uri)
            .addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        val chooser = Intent.createChooser(params.createIntent(), getString(R.string.choose_photo))
        if (camera.resolveActivity(packageManager) != null) {
            chooser.putExtra(Intent.EXTRA_INITIAL_INTENTS, arrayOf(camera))
        }
        return try {
            pickFile.launch(chooser)
            true
        } catch (e: ActivityNotFoundException) {
            fileCallback = null
            false
        }
    }

    private fun openExternal(uri: Uri) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, uri))
        } catch (_: ActivityNotFoundException) {
        }
    }

    /** Lo que la web puede pedir a la app (window.LlamaditApp). */
    inner class Bridge {
        @JavascriptInterface
        fun share(text: String) = runOnUiThread {
            val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
            startActivity(Intent.createChooser(send, getString(R.string.share)))
        }

        /** Versión de esta app, para la pantalla Actualizaciones de la web. */
        @JavascriptInterface
        fun appVersion(): String = AppUpdater.installedVersionName(this@MainActivity)

        /** "Buscar actualizaciones de esta app". */
        @JavascriptInterface
        fun checkAppUpdate() = runOnUiThread { AppUpdater.checkNow(this@MainActivity) }

        /** La versión nueva de esta app que hay (JSON con versionName y notes), o "". */
        @JavascriptInterface
        fun appUpdateInfo(): String = AppUpdater.availableJson(this@MainActivity)

        /** "Actualizar esta app" en la portada. */
        @JavascriptInterface
        fun installAppUpdate() = runOnUiThread { AppUpdater.installNow(this@MainActivity) }

        @JavascriptInterface
        fun googleToken(scope: String) = runOnUiThread { requestGoogleToken(scope) }

        // --- Notificaciones (Alerts) ---

        @JavascriptInterface
        fun alertsConfig(): String = Alerts.configJson(this@MainActivity)

        @JavascriptInterface
        fun setAlerts(json: String) = Alerts.configure(this@MainActivity, json)

        @JavascriptInterface
        fun setAlertAccounts(json: String) = Alerts.setAccounts(this@MainActivity, json)

        @JavascriptInterface
        fun alertsSeen(device: String, at: String) = Alerts.markSeen(this@MainActivity, device, at)

        @JavascriptInterface
        fun checkAlerts() {
            thread { Alerts.check(this@MainActivity).let { n -> runOnUiThread { if (!isDestroyed) alertsChanged(n) } } }
        }

        /** Permiso de notificaciones: la pregunta de Android o, si ya se negó, los ajustes. */
        @JavascriptInterface
        fun allowAlerts() = runOnUiThread {
            if (Build.VERSION.SDK_INT >= 33 && shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)) {
                askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName))
            }
        }

        /** Que Android no retrase las revisiones por ahorrar batería. */
        @SuppressLint("BatteryLife")
        @JavascriptInterface
        fun allowBackground() = runOnUiThread {
            startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:$packageName")))
        }

        /** El móvil de la notificación que se ha tocado (una sola vez), o "". */
        @JavascriptInterface
        fun takeDeviceToOpen(): String = deviceToOpen.also { deviceToOpen = "" }

        // --- Idioma (Lang) ---

        /** Idioma en uso ("es", "en"…): el elegido o el del móvil. */
        @JavascriptInterface
        fun language(): String = resources.configuration.locales[0].language

        @JavascriptInterface
        fun setLanguage(tag: String) = runOnUiThread {
            Lang.choose(this@MainActivity, tag)
            recreate()
        }
    }
}
