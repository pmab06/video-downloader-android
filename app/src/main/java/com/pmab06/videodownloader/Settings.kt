package com.pmab06.videodownloader

import android.content.Context
import android.os.Environment

enum class Kind { VIDEO, AUDIO }

enum class Quality(val label: String, val height: Int?) {
    BEST("Melhor", null),
    P1080("1080p", 1080),
    P720("720p", 720),
    P480("480p", 480);

    /** Mesmo seletor do app de Windows; aqui sempre há ffmpeg para juntar vídeo e áudio. */
    fun format(): String {
        val limit = height?.let { "[height<=$it]" } ?: ""
        return "bestvideo$limit[ext=mp4]+bestaudio[ext=m4a]/bestvideo$limit+bestaudio/best$limit/best"
    }
}

object Folders {
    // O MediaStore só aceita cada tipo de arquivo em certas pastas da raiz.
    val VIDEO_ROOTS = listOf(Environment.DIRECTORY_MOVIES, Environment.DIRECTORY_DOWNLOADS, Environment.DIRECTORY_DCIM)
    val AUDIO_ROOTS = listOf(Environment.DIRECTORY_MUSIC, Environment.DIRECTORY_DOWNLOADS)
    const val DEFAULT_NAME = "Video Downloader"
}

class Settings(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("settings", Context.MODE_PRIVATE)

    var autoPaste: Boolean
        get() = prefs.getBoolean("auto_paste", true)
        set(value) = prefs.edit().putBoolean("auto_paste", value).apply()

    var shortcutNotification: Boolean
        get() = prefs.getBoolean("shortcut_notification", true)
        set(value) = prefs.edit().putBoolean("shortcut_notification", value).apply()

    var quality: Quality
        get() = Quality.entries.firstOrNull { it.name == prefs.getString("quality", null) } ?: Quality.BEST
        set(value) = prefs.edit().putString("quality", value.name).apply()

    fun root(kind: Kind): String {
        val allowed = if (kind == Kind.AUDIO) Folders.AUDIO_ROOTS else Folders.VIDEO_ROOTS
        return prefs.getString("root_${kind.name}", null)?.takeIf { it in allowed } ?: allowed.first()
    }

    fun folderName(kind: Kind): String =
        prefs.getString("folder_${kind.name}", null)?.takeIf { it.isNotBlank() } ?: Folders.DEFAULT_NAME

    fun setFolder(kind: Kind, root: String, name: String) {
        val clean = name.trim().replace(Regex("""[\\:*?"<>|]"""), "").trim('/', ' ')
        prefs.edit().putString("root_${kind.name}", root).putString("folder_${kind.name}", clean).apply()
    }

    /** Caminho relativo à memória interna, ex.: "Movies/Video Downloader". */
    fun relativePath(kind: Kind): String = "${root(kind)}/${folderName(kind)}"

    var lastClipStamp: Long
        get() = prefs.getLong("last_clip_stamp", 0)
        set(value) = prefs.edit().putLong("last_clip_stamp", value).apply()

    var history: String?
        get() = prefs.getString("history", null)
        set(value) = prefs.edit().putString("history", value).apply()

    var lastUpdateCheck: Long
        get() = prefs.getLong("last_update_check", 0)
        set(value) = prefs.edit().putLong("last_update_check", value).apply()

    var askedNotifications: Boolean
        get() = prefs.getBoolean("asked_notifications", false)
        set(value) = prefs.edit().putBoolean("asked_notifications", value).apply()
}
