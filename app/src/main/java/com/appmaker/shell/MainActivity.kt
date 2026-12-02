package com.appmaker.shell

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.webkit.PermissionRequest
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {

    // ============================================================
    //  CONFIG — this decides WHAT app this is.
    //  - Load a local web app bundled in assets/www:  "file:///android_asset/www/index.html"
    //  - Or wrap a website (needs INTERNET perm):      "https://example.com"
    // ============================================================
    private val startUrl = "file:///android_asset/www/index.html"

    private lateinit var webView: WebView

    private var filePathCallback: ValueCallback<Array<Uri>>? = null

    private val fileChooser =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            val cb = filePathCallback ?: return@registerForActivityResult
            val uris: Array<Uri>? =
                if (result.resultCode == Activity.RESULT_OK) {
                    WebChromeClient.FileChooserParams.parseResult(result.resultCode, result.data)
                } else null
            cb.onReceiveValue(uris)
            filePathCallback = null
        }

    private val permLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        askRuntimePermissions()

        webView = WebView(this)
        setContentView(webView)

        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            allowFileAccess = true
            allowContentAccess = true
            mediaPlaybackRequiresUserGesture = false
            databaseEnabled = true
            // So pages can use the device camera via getUserMedia / <input capture>
            mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
        }

        webView.webViewClient = WebViewClient()

        webView.webChromeClient = object : WebChromeClient() {
            // Grant the web page camera/mic when it asks (we already hold the OS perms)
            override fun onPermissionRequest(request: PermissionRequest) {
                runOnUiThread { request.grant(request.resources) }
            }

            // Let <input type="file"> open the gallery / file manager
            override fun onShowFileChooser(
                wv: WebView?,
                callback: ValueCallback<Array<Uri>>?,
                params: FileChooserParams?
            ): Boolean {
                filePathCallback?.onReceiveValue(null)
                filePathCallback = callback
                val intent = params?.createIntent() ?: Intent(Intent.ACTION_GET_CONTENT).apply {
                    type = "*/*"
                    addCategory(Intent.CATEGORY_OPENABLE)
                }
                return try {
                    fileChooser.launch(intent)
                    true
                } catch (e: Exception) {
                    filePathCallback = null
                    false
                }
            }
        }

        // JS bridge: lets the web page call native features, e.g.
        //   AndroidBridge.saveImage(dataUrl)  -> saves into the phone gallery
        //   AndroidBridge.toast("hello")
        webView.addJavascriptInterface(Bridge(), "AndroidBridge")

        webView.loadUrl(startUrl)
    }

    inner class Bridge {
        @android.webkit.JavascriptInterface
        fun toast(msg: String) {
            runOnUiThread { android.widget.Toast.makeText(this@MainActivity, msg, android.widget.Toast.LENGTH_SHORT).show() }
        }

        @android.webkit.JavascriptInterface
        fun saveImage(dataUrl: String): Boolean {
            return try {
                val base64 = dataUrl.substringAfter("base64,", dataUrl)
                val bytes = android.util.Base64.decode(base64, android.util.Base64.DEFAULT)
                val name = "IMG_" + System.currentTimeMillis() + ".png"
                val values = android.content.ContentValues().apply {
                    put(android.provider.MediaStore.Images.Media.DISPLAY_NAME, name)
                    put(android.provider.MediaStore.Images.Media.MIME_TYPE, "image/png")
                    if (Build.VERSION.SDK_INT >= 29) {
                        put(android.provider.MediaStore.Images.Media.RELATIVE_PATH, "Pictures/" + getString(R.string.app_name))
                    }
                }
                val uri = contentResolver.insert(
                    android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values
                ) ?: return false
                contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                toast("Saved to gallery")
                true
            } catch (e: Exception) {
                toast("Save failed: " + e.message)
                false
            }
        }
    }

    // Ask the user for the "dangerous" permissions this app declares.
    // Add/remove entries here to match AndroidManifest.xml.
    private fun askRuntimePermissions() {
        val wanted = mutableListOf<String>()

        fun need(p: String) {
            if (ContextCompat.checkSelfPermission(this, p) != PackageManager.PERMISSION_GRANTED) {
                wanted.add(p)
            }
        }

        need(Manifest.permission.CAMERA)
        if (Build.VERSION.SDK_INT >= 33) {
            need(Manifest.permission.READ_MEDIA_IMAGES)
            need(Manifest.permission.READ_MEDIA_VIDEO)
        } else {
            need(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
        if (Build.VERSION.SDK_INT <= 28) {
            need(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        }
        // Add more when a future app needs them, e.g.:
        // need(Manifest.permission.READ_CONTACTS)
        // need(Manifest.permission.RECORD_AUDIO)

        if (wanted.isNotEmpty()) permLauncher.launch(wanted.toTypedArray())
    }

    @Suppress("DEPRECATION")
    override fun onBackPressed() {
        if (webView.canGoBack()) webView.goBack() else super.onBackPressed()
    }
}
