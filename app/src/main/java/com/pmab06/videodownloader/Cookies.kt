package com.pmab06.videodownloader

import android.content.Context
import android.webkit.CookieManager
import java.io.File

/**
 * Cookies das contas em que o usuário entrou pela tela de login, num cookies.txt (formato
 * Netscape) que vai para o yt-dlp com --cookies. Fica na pasta privada do app.
 */
object Cookies {
    enum class Site(val label: String, val loginUrl: String, val domain: String, val sessionCookie: String) {
        INSTAGRAM("Instagram", "https://www.instagram.com/accounts/login/", "instagram.com", "sessionid"),
    }

    private const val ONE_YEAR_S = 365L * 24 * 60 * 60

    private fun file(context: Context) = File(context.filesDir, "cookies.txt")

    fun path(context: Context): String? = file(context).takeIf { it.length() > 0 }?.absolutePath

    fun isLoggedIn(context: Context, site: Site): Boolean =
        file(context).takeIf { it.exists() }?.readLines()
            ?.any { it.startsWith(".${site.domain}\t") && it.split('\t').getOrNull(5) == site.sessionCookie } == true

    /** Lê os cookies que a WebView guardou para o site; retorna false se ainda não há sessão. */
    fun saveFromWebView(context: Context, site: Site): Boolean {
        val raw = CookieManager.getInstance().getCookie("https://www.${site.domain}") ?: return false
        val pairs = raw.split(';').mapNotNull { part ->
            val (name, value) = part.trim().split('=', limit = 2).takeIf { it.size == 2 } ?: return@mapNotNull null
            name to value
        }
        if (pairs.none { it.first == site.sessionCookie }) return false

        // A WebView não informa a validade de cada cookie: marca um ano, o servidor manda renovar antes.
        val expires = System.currentTimeMillis() / 1000 + ONE_YEAR_S
        val others = file(context).takeIf { it.exists() }?.readLines()
            ?.filter { it.isNotBlank() && !it.startsWith("#") && !it.startsWith(".${site.domain}\t") }
            .orEmpty()
        val lines = pairs.map { (name, value) -> listOf(".${site.domain}", "TRUE", "/", "TRUE", expires, name, value).joinToString("\t") }
        file(context).writeText((listOf("# Netscape HTTP Cookie File") + others + lines).joinToString("\n", postfix = "\n"))
        return true
    }

    fun logout(context: Context, site: Site) {
        val f = file(context)
        if (f.exists()) {
            val kept = f.readLines().filter { !it.startsWith(".${site.domain}\t") }
            f.writeText(kept.joinToString("\n", postfix = "\n"))
        }
        // Limpa a sessão da WebView também, senão a próxima tela de login já entra sozinha.
        val manager = CookieManager.getInstance()
        manager.getCookie("https://www.${site.domain}")?.split(';')?.forEach { part ->
            val name = part.trim().substringBefore('=')
            manager.setCookie("https://www.${site.domain}", "$name=; Max-Age=0; Domain=.${site.domain}; Path=/")
        }
        manager.flush()
    }
}
