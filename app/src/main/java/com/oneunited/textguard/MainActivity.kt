package com.oneunited.textguard

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.View
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

private const val TEXTGUARD_URL = "https://ca-oneunited.com/smishing/index.php"

class MainActivity : AppCompatActivity() {

    private lateinit var statusContainer: View
    private lateinit var statusText: TextView
    private lateinit var enableButton: Button
    private lateinit var webView: WebView
    private lateinit var resultPanel: ScrollView
    private lateinit var resultVerdictBadge: TextView
    private lateinit var resultTitleText: TextView
    private lateinit var resultExplanationText: TextView
    private lateinit var resultMessageText: TextView
    private lateinit var backToAppButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        statusContainer        = findViewById(R.id.statusContainer)
        statusText              = findViewById(R.id.statusText)
        enableButton             = findViewById(R.id.enableButton)
        webView                  = findViewById(R.id.webView)
        resultPanel              = findViewById(R.id.resultPanel)
        resultVerdictBadge       = findViewById(R.id.resultVerdictBadge)
        resultTitleText          = findViewById(R.id.resultTitleText)
        resultExplanationText    = findViewById(R.id.resultExplanationText)
        resultMessageText        = findViewById(R.id.resultMessageText)
        backToAppButton          = findViewById(R.id.backToAppButton)

        webView.settings.javaScriptEnabled = true
        webView.settings.domStorageEnabled = true
        webView.webViewClient = WebViewClient()

        enableButton.setOnClickListener { requestNeededPermissions() }
        backToAppButton.setOnClickListener { showWebView() }

        handleIntent(intent)
        refreshStatus()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        val verdict = intent?.getStringExtra("notif_verdict")
        if (!verdict.isNullOrBlank()) {
            showScanResult(
                verdict = verdict,
                title = intent.getStringExtra("notif_title") ?: "",
                explanation = intent.getStringExtra("notif_explanation") ?: "",
                message = intent.getStringExtra("notif_message") ?: ""
            )
        } else if (webView.url.isNullOrBlank()) {
            showWebView()
        }
    }

    private fun showScanResult(verdict: String, title: String, explanation: String, message: String) {
        resultPanel.visibility = View.VISIBLE
        webView.visibility = View.GONE

        val color = when (verdict.lowercase()) {
            "dangerous"  -> "#B23B3B"
            "suspicious" -> "#A9740F"
            else         -> "#1F8A5F"
        }
        resultVerdictBadge.text = verdict.replaceFirstChar { it.uppercase() }
        resultVerdictBadge.setBackgroundColor(Color.parseColor(color))
        resultTitleText.text = title
        resultExplanationText.text = explanation
        resultMessageText.text = message
    }

    private fun showWebView() {
        resultPanel.visibility = View.GONE
        webView.visibility = View.VISIBLE
        if (webView.url.isNullOrBlank()) {
            webView.loadUrl(TEXTGUARD_URL)
        }
    }

    override fun onResume() {
        super.onResume()
        refreshStatus()
    }

    private fun refreshStatus() {
        if (hasSmsPermission()) {
            statusContainer.visibility = View.GONE
        } else {
            statusContainer.visibility = View.VISIBLE
            statusText.text = "Auto-scan is OFF. Tap below to let TextGuard check incoming texts automatically."
            enableButton.visibility = View.VISIBLE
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
