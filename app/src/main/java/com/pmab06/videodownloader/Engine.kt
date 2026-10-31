package com.pmab06.videodownloader

import android.content.Context
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL

/**
 * O Python e o yt-dlp só são carregados na hora do primeiro download ou atualização:
 * abrir o app ou deixá-lo de lado não gasta nada com eles.
 */
object Engine {
    // O YouTube muda com frequência e o yt-dlp embutido na biblioteca envelhece rápido.
    private const val UPDATE_INTERVAL_MS = 24 * 60 * 60 * 1000L

    @Volatile
    private var ready = false

    @Synchronized
    fun init(context: Context) {
        if (ready) return
        YoutubeDL.getInstance().init(context.applicationContext)
        FFmpeg.getInstance().init(context.applicationContext)
        ready = true
    }

    fun version(context: Context): String? = YoutubeDL.getInstance().versionName(context.applicationContext)

    /** Retorna true se baixou uma versão nova. */
    @Synchronized
    fun update(context: Context): Boolean {
        init(context)
        val status = YoutubeDL.getInstance().updateYoutubeDL(context.applicationContext, YoutubeDL.UpdateChannel.STABLE)
        Settings(context).lastUpdateCheck = System.currentTimeMillis()
        return status == YoutubeDL.UpdateStatus.DONE
    }

    /**
     * Antes de um download: na primeira vez e depois a cada 24 h, troca o yt-dlp embutido pelo
     * mais recente. Sem internet ou com o GitHub fora do ar, segue com a versão que tem.
     */
    fun updateIfStale(context: Context) {
        val settings = Settings(context)
        val never = version(context) == null
        if (!never && System.currentTimeMillis() - settings.lastUpdateCheck < UPDATE_INTERVAL_MS) return
        runCatching { update(context) }
    }
}
