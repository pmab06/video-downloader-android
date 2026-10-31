package com.pmab06.videodownloader

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.pmab06.videodownloader.ui.QuickSheet
import com.pmab06.videodownloader.ui.VDTheme

/**
 * Abre por cima do app atual a partir do "Compartilhar", do bloco das configurações rápidas
 * ou do atalho na notificação. Ao ganhar foco, lê o link copiado; os botões MP4/MP3 da
 * notificação já trazem o formato escolhido, então o download começa direto.
 */
class QuickActivity : ComponentActivity() {
    companion object {
        private const val ACTION_CLIPBOARD = "com.pmab06.videodownloader.CLIPBOARD"
        private const val EXTRA_KIND = "kind"

        fun clipboardIntent(context: Context, kind: Kind?): Intent =
            Intent(context, QuickActivity::class.java).setAction(ACTION_CLIPBOARD).apply {
                if (kind != null) putExtra(EXTRA_KIND, kind.name)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
    }

    private var link by mutableStateOf<String?>(null)
    private var loading by mutableStateOf(false)
    private var waitingForFocus = false
    private var autoKind: Kind? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        handle(intent)
        val settings = Settings(this)
        setContent {
            VDTheme {
                QuickSheet(
                    link = link,
                    loading = loading,
                    initialQuality = settings.quality,
                    onPaste = { readClipboard() },
                    onDownload = ::start,
                    onDismiss = ::finish,
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handle(intent)
    }

    private fun handle(intent: Intent?) {
        when (intent?.action) {
            Intent.ACTION_SEND -> {
                link = Links.findAnyUrl(intent.getStringExtra(Intent.EXTRA_TEXT))
                loading = false
            }
            ACTION_CLIPBOARD -> {
                autoKind = intent.getStringExtra(EXTRA_KIND)?.let { runCatching { Kind.valueOf(it) }.getOrNull() }
                loading = true
                waitingForFocus = true
                if (hasWindowFocus()) onWindowFocusChanged(true)
            }
            else -> loading = false
        }
    }

    // A área de transferência só pode ser lida com a janela em foco.
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus && waitingForFocus) {
            waitingForFocus = false
            readClipboard()
            val kind = autoKind
            val url = link
            if (kind != null && url != null) start(url, kind, Settings(this).quality)
        }
    }

    private fun readClipboard() {
        link = Clipboard.readVideoUrl(this, onlyNew = false, anyUrl = true)
        loading = false
    }

    private fun start(url: String, kind: Kind, quality: Quality) {
        val clean = Links.findAnyUrl(url)
        if (clean == null) {
            Toast.makeText(this, "Isso não parece um link", Toast.LENGTH_SHORT).show()
            return
        }
        Settings(this).quality = quality
        DownloadService.enqueue(this, clean, kind, quality)
        val label = if (kind == Kind.AUDIO) "MP3" else "MP4"
        Toast.makeText(this, "Baixando $label… acompanhe na notificação", Toast.LENGTH_SHORT).show()
        finish()
    }
}
