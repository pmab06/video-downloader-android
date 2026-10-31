package com.pmab06.videodownloader

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import android.webkit.MimeTypeMap
import java.io.File
import java.io.IOException

/**
 * O yt-dlp baixa no cache do app (cria .part, renomeia e junta arquivos, o que as pastas
 * públicas não aceitam bem); no fim o arquivo pronto é copiado para a pasta do tipo dele.
 */
object Storage {
    fun save(context: Context, source: File, kind: Kind, relativePath: String): Uri {
        val ext = source.extension.lowercase()
        val mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
            ?: if (kind == Kind.AUDIO) "audio/mpeg" else "video/mp4"
        val root = relativePath.substringBefore('/')
        val volume = MediaStore.VOLUME_EXTERNAL_PRIMARY
        val collection = when {
            root == Environment.DIRECTORY_DOWNLOADS -> MediaStore.Downloads.getContentUri(volume)
            kind == Kind.AUDIO -> MediaStore.Audio.Media.getContentUri(volume)
            else -> MediaStore.Video.Media.getContentUri(volume)
        }
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, source.name)
            put(MediaStore.MediaColumns.MIME_TYPE, mime)
            put(MediaStore.MediaColumns.RELATIVE_PATH, "$relativePath/")
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(collection, values) ?: throw IOException("não foi possível criar o arquivo em $relativePath")
        try {
            resolver.openOutputStream(uri)?.use { out -> source.inputStream().use { it.copyTo(out, 1 shl 16) } }
                ?: throw IOException("não foi possível gravar em $relativePath")
            resolver.update(uri, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null)
        } catch (e: Exception) {
            resolver.delete(uri, null, null)
            throw e
        }
        return uri
    }

    fun mimeOf(context: Context, uri: Uri, kind: Kind): String =
        runCatching { context.contentResolver.getType(uri) }.getOrNull()
            ?: if (kind == Kind.AUDIO) "audio/mpeg" else "video/mp4"
}

/** Abrir ou compartilhar um arquivo baixado (o Android não tem um "abrir pasta" confiável). */
object Files {
    fun viewIntent(context: Context, uri: Uri, kind: Kind): Intent =
        Intent(Intent.ACTION_VIEW).setDataAndType(uri, Storage.mimeOf(context, uri, kind))
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)

    fun shareIntent(context: Context, uri: Uri, kind: Kind): Intent = Intent.createChooser(
        Intent(Intent.ACTION_SEND).setType(Storage.mimeOf(context, uri, kind)).putExtra(Intent.EXTRA_STREAM, uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION),
        null,
    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    /** Tenta abrir; retorna false se o arquivo foi apagado ou não há app para ele. */
    fun open(context: Context, uri: Uri, kind: Kind): Boolean {
        val exists = runCatching { context.contentResolver.openFileDescriptor(uri, "r")?.close() }.isSuccess
        if (!exists) return false
        return runCatching { context.startActivity(viewIntent(context, uri, kind)) }.isSuccess
    }

    fun share(context: Context, uri: Uri, kind: Kind) {
        runCatching { context.startActivity(shareIntent(context, uri, kind)) }
    }
}
