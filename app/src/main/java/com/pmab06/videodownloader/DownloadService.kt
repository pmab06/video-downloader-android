package com.pmab06.videodownloader

import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import android.os.SystemClock
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLException
import com.yausername.youtubedl_android.YoutubeDLRequest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import java.io.File
import java.util.concurrent.atomic.AtomicInteger

/**
 * Só existe enquanto há downloads: baixa um por vez, mostra o progresso na notificação
 * e se encerra quando a fila esvazia.
 */
class DownloadService : Service() {
    companion object {
        private const val ACTION_DOWNLOAD = "download"
        private const val ACTION_CANCEL = "cancel"
        private const val EXTRA_ID = "id"
        private val SIDE_FILES = setOf("part", "ytdl", "jpg", "jpeg", "webp", "png")
        private val POSTPROCESSORS = listOf("[Merger]", "[ExtractAudio]", "[EmbedThumbnail]", "[Metadata]", "[VideoConvertor]")

        fun enqueue(context: Context, url: String, kind: Kind, quality: Quality): Task {
            val task = Task(url = url, kind = kind, quality = quality)
            Downloads.add(task)
            val intent = Intent(context, DownloadService::class.java).setAction(ACTION_DOWNLOAD).putExtra(EXTRA_ID, task.id)
            ContextCompat.startForegroundService(context, intent)
            return task
        }

        fun cancelIntent(context: Context, id: String): Intent =
            Intent(context, DownloadService::class.java).setAction(ACTION_CANCEL).putExtra(EXTRA_ID, id)

        fun cancel(context: Context, id: String) {
            runCatching { context.startService(cancelIntent(context, id)) }
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val queue = Channel<String>(Channel.UNLIMITED)
    private val pending = AtomicInteger(0)
    @Volatile private var lastStartId = 0
    @Volatile private var currentId: String? = null
    private var lastNotify = 0L

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        scope.launch { for (id in queue) run(id) }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        lastStartId = startId
        val id = intent?.getStringExtra(EXTRA_ID)
        when (intent?.action) {
            ACTION_DOWNLOAD -> {
                val task = id?.let(Downloads::get)
                if (task != null) pending.incrementAndGet()
                // Precisa ir para primeiro plano logo, senão o Android encerra o serviço.
                val shown = currentId?.let(Downloads::get) ?: task ?: Task(url = "", kind = Kind.VIDEO)
                goForeground(shown)
                if (task != null) queue.trySend(task.id) else stopIfIdle()
            }
            ACTION_CANCEL -> {
                id?.let(::cancelTask)
                stopIfIdle()
            }
            else -> stopIfIdle()
        }
        return START_NOT_STICKY
    }

    private fun goForeground(task: Task) {
        ServiceCompat.startForeground(
            this, Notifications.ID_SERVICE, Notifications.progress(this, task, queued()),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
        )
    }

    private fun queued() = (pending.get() - 1).coerceAtLeast(0)

    private fun cancelTask(id: String) {
        val task = Downloads.get(id) ?: return
        if (!task.state.active) return
        Downloads.update(this, id) { it.copy(state = State.CANCELED, message = "Cancelado") }
        if (id == currentId) YoutubeDL.getInstance().destroyProcessById(id)
    }

    private fun stopIfIdle() {
        if (pending.get() <= 0) {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
            stopSelfResult(lastStartId)
        }
    }

    private fun run(id: String) {
        try {
            val task = Downloads.get(id)
            if (task != null && task.state == State.QUEUED) download(task)
        } finally {
            currentId = null
            pending.decrementAndGet()
            stopIfIdle()
        }
    }

    private fun download(task: Task) {
        currentId = task.id
        setState(task.id, force = true) { it.copy(state = State.PREPARING) }
        val workDir = File(cacheDir, "downloads/${task.id}").apply { deleteRecursively(); mkdirs() }
        try {
            Engine.init(this)
            Engine.updateIfStale(this)
            if (Downloads.get(task.id)?.state == State.CANCELED) return
            try {
                runYtDlp(task, workDir)
            } catch (e: YoutubeDLException) {
                // Um 403 do YouTube costuma ser yt-dlp desatualizado: se houver versão nova, tenta mais uma vez.
                if (Downloads.get(task.id)?.state == State.CANCELED || !Errors.isYoutubeBlock(task.url, e.message) ||
                    !runCatching { Engine.update(this) }.getOrDefault(false)
                ) throw e
                workDir.listFiles()?.forEach { it.deleteRecursively() }
                setState(task.id, force = true) { it.copy(state = State.PREPARING, progress = 0f) }
                runYtDlp(task, workDir)
            }
            if (Downloads.get(task.id)?.state == State.CANCELED) return

            val file = workDir.listFiles()
                ?.filter { it.isFile && it.extension.lowercase() !in SIDE_FILES }
                ?.maxByOrNull { it.length() }
                ?: throw YoutubeDLException("o yt-dlp terminou sem gerar arquivo")
            val title = file.nameWithoutExtension.replace(Regex("\\s*\\[[\\w-]+]$"), "")
            setState(task.id, force = true) { it.copy(state = State.PROCESSING, progress = 100f, title = title) }

            val folder = Settings(this).relativePath(task.kind)
            val uri = Storage.save(this, file, task.kind, folder)
            finish(task.id) { it.copy(state = State.DONE, progress = 100f, title = title, uri = uri.toString(), folder = folder) }
        } catch (e: YoutubeDL.CanceledException) {
            finish(task.id) { it.copy(state = State.CANCELED, message = "Cancelado") }
        } catch (e: Exception) {
            if (Downloads.get(task.id)?.state != State.CANCELED) {
                val error = Errors.describe(this, task.url, e)
                finish(task.id) { it.copy(state = State.FAILED, message = error.message, loginSite = error.loginSite) }
            }
        } finally {
            workDir.deleteRecursively()
        }
    }

    private fun runYtDlp(task: Task, workDir: File) {
        val request = YoutubeDLRequest(task.url).apply {
            addOption("--no-playlist")
            addOption("--no-mtime")
            // A biblioteca desliga o cache por padrão; com ele, a solução do desafio JS do YouTube é reaproveitada.
            addOption("--cache-dir", File(filesDir, "yt-dlp-cache").absolutePath)
            Cookies.path(this@DownloadService)?.let { addOption("--cookies", it) }
            addOption("-o", File(workDir, "%(title).150B [%(id)s].%(ext)s").absolutePath)
            if (task.kind == Kind.AUDIO) {
                addOption("-f", "bestaudio/best")
                addOption("-x")
                addOption("--audio-format", "mp3")
                addOption("--audio-quality", "192K")
                addOption("--embed-metadata")
            } else {
                addOption("-f", task.quality.format())
                addOption("--merge-output-format", "mp4")
            }
        }
        YoutubeDL.getInstance().execute(request, task.id, false) { progress, _, line ->
            onProgress(task.id, progress, line)
        }
    }

    private fun onProgress(id: String, progress: Float, line: String) {
        if (Downloads.get(id)?.state == State.CANCELED) return
        when {
            POSTPROCESSORS.any(line::startsWith) ->
                setState(id, force = true) { it.copy(state = State.PROCESSING, progress = 100f) }
            progress > 0f -> setState(id) { it.copy(state = State.DOWNLOADING, progress = progress) }
        }
    }

    /** O Android descarta atualizações de notificação muito frequentes: limita a ~3 por segundo. */
    private fun setState(id: String, force: Boolean = false, transform: (Task) -> Task) {
        Downloads.update(this, id, transform)
        val now = SystemClock.elapsedRealtime()
        if (!force && now - lastNotify < 350) return
        lastNotify = now
        val task = Downloads.get(id)?.takeIf { it.state.active } ?: return
        if (Notifications.canNotify(this)) {
            getSystemService(NotificationManager::class.java)
                .notify(Notifications.ID_SERVICE, Notifications.progress(this, task, queued()))
        }
    }

    private fun finish(id: String, transform: (Task) -> Task) {
        Downloads.update(this, id, transform)
        Downloads.get(id)?.takeIf { it.state == State.DONE || it.state == State.FAILED }?.let {
            Notifications.finished(this, it)
        }
    }

    override fun onDestroy() {
        currentId?.let { YoutubeDL.getInstance().destroyProcessById(it) }
        scope.cancel()
        super.onDestroy()
    }
}
