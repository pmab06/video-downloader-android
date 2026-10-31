package com.pmab06.videodownloader

import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context

/**
 * O Android só deixa ler a área de transferência com um app em primeiro plano e com foco.
 * Por isso a leitura acontece ao abrir o app, a folha rápida, o bloco ou a notificação.
 */
object Clipboard {
    /**
     * Retorna o link de vídeo copiado, ou null. Com [onlyNew], ignora uma cópia que já foi vista:
     * o carimbo de hora da descrição muda a cada cópia e lê-lo não dispara o aviso de "colado"
     * do Android 12+, como o contador da área de transferência do Windows.
     */
    fun readVideoUrl(context: Context, onlyNew: Boolean, anyUrl: Boolean = false): String? {
        val manager = context.getSystemService(ClipboardManager::class.java) ?: return null
        val description = manager.primaryClipDescription ?: return null
        if (!description.hasMimeType(ClipDescription.MIMETYPE_TEXT_PLAIN) &&
            !description.hasMimeType(ClipDescription.MIMETYPE_TEXT_HTML) &&
            !description.hasMimeType(ClipDescription.MIMETYPE_TEXT_URILIST)
        ) return null

        val settings = Settings(context)
        if (onlyNew && description.timestamp != 0L && description.timestamp == settings.lastClipStamp) return null
        settings.lastClipStamp = description.timestamp

        val text = manager.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(context)
        return if (anyUrl) Links.findAnyUrl(text) else Links.findVideoUrl(text)
    }
}
