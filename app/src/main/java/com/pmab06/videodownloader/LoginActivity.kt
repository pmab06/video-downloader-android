package com.pmab06.videodownloader

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.webkit.CookieManager
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.pmab06.videodownloader.ui.AppIcons
import com.pmab06.videodownloader.ui.VDTheme

/**
 * Página de login do próprio site numa WebView: o usuário entra na conta dele e o app
 * só guarda os cookies da sessão para o yt-dlp. A senha nunca passa pelo app.
 */
class LoginActivity : ComponentActivity() {
    companion object {
        private const val EXTRA_SITE = "site"

        fun intent(context: Context, site: Cookies.Site): Intent =
            Intent(context, LoginActivity::class.java).putExtra(EXTRA_SITE, site.name)
    }

    private lateinit var site: Cookies.Site
    private var webView: WebView? = null

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        site = intent.getStringExtra(EXTRA_SITE)?.let { runCatching { Cookies.Site.valueOf(it) }.getOrNull() }
            ?: run { finish(); return }

        setContent {
            VDTheme {
                var loading by remember { mutableStateOf(true) }
                BackHandler { if (webView?.canGoBack() == true) webView?.goBack() else finish() }
                Surface(color = MaterialTheme.colorScheme.surface) {
                    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()) {
                        Row(Modifier.fillMaxWidth().padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = ::finish) { Icon(AppIcons.Close, "Fechar") }
                            Column(Modifier.weight(1f)) {
                                Text("Entrar no ${site.label}", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Só os cookies da sessão ficam salvos no app",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
                        AndroidView(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            factory = { context ->
                                WebView(context).apply {
                                    webView = this
                                    CookieManager.getInstance().setAcceptCookie(true)
                                    CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                                    settings.javaScriptEnabled = true
                                    settings.domStorageEnabled = true
                                    // Alguns sites recusam login quando veem o "; wv" de WebView no user agent.
                                    settings.userAgentString = settings.userAgentString.replace("; wv", "")
                                    webViewClient = object : WebViewClient() {
                                        override fun onPageStarted(view: WebView, url: String?, favicon: android.graphics.Bitmap?) {
                                            loading = true
                                        }

                                        override fun onPageFinished(view: WebView, url: String?) {
                                            loading = false
                                            checkLogin()
                                        }
                                    }
                                    loadUrl(site.loginUrl)
                                }
                            },
                        )
                    }
                }
            }
        }
    }

    private fun checkLogin() {
        CookieManager.getInstance().flush()
        if (Cookies.saveFromWebView(this, site)) {
            Toast.makeText(this, "Conta do ${site.label} conectada", Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    override fun onDestroy() {
        webView?.destroy()
        webView = null
        super.onDestroy()
    }
}
