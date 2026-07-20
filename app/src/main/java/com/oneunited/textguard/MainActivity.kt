package com.oneunited.textguard

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

/**
 * Thin native shell around the existing TextGuard web app (check.php, history.php,
 * about.php etc. keep running exactly as-is, loaded here in a WebView) plus the one
 * thing a website can never do on its own: request permission to see incoming SMS
 * and hand them to SmsReceiver for automatic background scanning.
 *
 * CHANGE THIS to your real deployed URL before building:
 */
private const val TEXTGUARD_URL = "https://ca-oneunited.com/smishing/index.php"

class MainActivity : AppCompatActivity() {

    private lateinit var statusText: TextView
    private lateinit var enableButton: Button
    private lateinit var webView: WebView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        statusText   = findViewById(R.id.statusText)
        enableButton = findViewById(R.id.enableButton)
        webView      = findViewById(R.id.webView)

        webView.settings.javaScriptEnabled = true
        webView.settings.domStorageEnabled = true
        webView.webViewClient = WebViewClient()
        webView.loadUrl(TEXTGUARD_URL)

        enableButton.setOnClickListener { requestNeededPermissions() }
        refreshStatus()
    }

    override fun onResume() {
        super.onResume()
        refreshStatus()
    }

    private fun refreshStatus() {
        if (hasSmsPermission()) {
            statusText.text = "Auto-scan is ON — incoming texts are checked automatically."
            enableButton.visibility = android.view.View.GONE
        } else {
            statusText.text = "Auto-scan is OFF. Tap below to let TextGuard check incoming texts automatically."
            enableButton.visibility = android.view.View.VISIBLE
        }
    }

    private fun hasSmsPermission(): Boolean {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.RECEIVE_SMS) ==
                PackageManager.PERMISSION_GRANTED
    }

    private fun requestNeededPermissions() {
        val perms = mutableListOf(Manifest.permission.RECEIVE_SMS)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            perms.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        ActivityCompat.requestPermissions(this, perms.toTypedArray(), 100)
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        refreshStatus()
    }
}
