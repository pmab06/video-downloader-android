package com.pmab06.videodownloader

import android.content.Context

/** Traduz os erros mais comuns do yt-dlp em algo que diga o que fazer. */
object Errors {
    class Described(val message: String, val loginSite: Cookies.Site? = null)

    private fun isYoutube(url: String) = Regex("""(youtube\.com|youtu\.be)/""", RegexOption.IGNORE_CASE).containsMatchIn(url)
    private fun isInstagram(url: String) = url.contains("instagram.com/", ignoreCase = true)

    fun isYoutubeBlock(url: String, text: String?): Boolean {
        if (!isYoutube(url) || text == null) return false
        return text.contains("403") || text.contains("Forbidden") || text.contains("Sign in to confirm", true) ||
            text.contains("Requested format is not available") || text.contains("nsig", true) ||
            text.contains("challenge", true)
    }

    private fun lastErrorLine(text: String): String {
        val lines = text.lines().filter { it.isNotBlank() }
        val line = lines.lastOrNull { it.contains("ERROR:") } ?: lines.firstOrNull() ?: text
        return line.substringAfter("ERROR: ").trim().take(200)
    }

    fun describe(context: Context, url: String, e: Exception): Described {
        val text = e.message ?: e.cause?.message ?: e.javaClass.simpleName
        val raw = lastErrorLine(text)
        return when {
            isInstagram(url) && (text.contains("cookies", true) || text.contains("login", true) ||
                text.contains("rate-limit", true) || text.contains("authentication", true)) -> {
                val site = Cookies.Site.INSTAGRAM
                if (Cookies.isLoggedIn(context, site)) {
                    Described("O Instagram recusou mesmo com a conta conectada. Entre de novo e tente outra vez.", site)
                } else {
                    Described("O Instagram pede login para baixar este vídeo.", site)
                }
            }
            isYoutubeBlock(url, text) && text.contains("Sign in to confirm", true) ->
                Described("O YouTube pediu verificação de robô para esta rede. Tente de novo mais tarde ou em outra rede (Wi-Fi/dados).")
            isYoutubeBlock(url, text) ->
                Described("O YouTube bloqueou o download ($raw). Atualize o yt-dlp nas configurações e tente de novo.")
            text.contains("Unsupported URL") -> Described("Este site ou link não é suportado.")
            text.contains("Unable to download webpage", true) || text.contains("Failed to resolve", true) ->
                Described("Sem conexão com o site. Verifique a internet.")
            else -> Described(raw)
        }
    }
}
