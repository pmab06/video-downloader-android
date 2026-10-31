package com.pmab06.videodownloader

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

object Notifications {
    private const val CH_PROGRESS = "progress"
    private const val CH_DONE = "done"
    private const val CH_SHORTCUT = "shortcut"
    const val ID_SERVICE = 1
    private const val ID_SHORTCUT = 2

    fun createChannels(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannels(
            listOf(
                NotificationChannel(CH_PROGRESS, "Downloads em andamento", NotificationManager.IMPORTANCE_LOW),
                NotificationChannel(CH_DONE, "Downloads concluídos", NotificationManager.IMPORTANCE_DEFAULT),
                NotificationChannel(CH_SHORTCUT, "Atalho de download", NotificationManager.IMPORTANCE_LOW).apply {
                    description = "Notificação fixa para baixar o link copiado com um toque"
                    setShowBadge(false)
                },
            )
        )
    }

    fun canNotify(context: Context) =
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    private fun notify(context: Context, id: Int, notification: Notification) {
        if (canNotify(context)) NotificationManagerCompat.from(context).notify(id, notification)
    }

    private fun activity(context: Context, code: Int, intent: Intent) =
        PendingIntent.getActivity(context, code, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

    private fun openApp(context: Context) =
        activity(context, 0, Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))

    // --- Atalho fixo ------------------------------------------------------------------------

    /**
     * Substitui o monitor em segundo plano do Windows: nenhum processo fica rodando, só a
     * notificação. Os botões abrem a folha rápida, que lê o link copiado e já começa a baixar.
     */
    fun showShortcut(context: Context) {
        val notification = NotificationCompat.Builder(context, CH_SHORTCUT)
            .setSmallIcon(R.drawable.ic_stat_download)
            .setContentTitle("Copiou um link de vídeo?")
            .setContentText("Toque para baixar em MP4 ou MP3")
            .setContentIntent(activity(context, 10, QuickActivity.clipboardIntent(context, null)))
            .addAction(0, "Baixar MP4", activity(context, 11, QuickActivity.clipboardIntent(context, Kind.VIDEO)))
            .addAction(0, "Baixar MP3", activity(context, 12, QuickActivity.clipboardIntent(context, Kind.AUDIO)))
            .setOngoing(true)
            .setSilent(true)
            .setShowWhen(false)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_RECOMMENDATION)
            .build()
        notify(context, ID_SHORTCUT, notification)
    }

    fun hideShortcut(context: Context) = NotificationManagerCompat.from(context).cancel(ID_SHORTCUT)

    // --- Downloads ----------------------------------------------------------------------------

    fun progress(context: Context, task: Task, queued: Int): Notification {
        val cancel = PendingIntent.getService(
            context, task.id.hashCode(), DownloadService.cancelIntent(context, task.id),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val phase = when (task.state) {
            State.PREPARING, State.QUEUED -> "Preparando…"
            State.PROCESSING -> if (task.kind == Kind.AUDIO) "Convertendo para MP3…" else "Finalizando o vídeo…"
            else -> "Baixando… ${task.progress.toInt()}%"
        }
        val text = if (queued > 0) "$phase · mais $queued na fila" else phase
        val indeterminate = task.state != State.DOWNLOADING || task.progress <= 0f
        return NotificationCompat.Builder(context, CH_PROGRESS)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle(task.title ?: if (task.kind == Kind.AUDIO) "Baixando MP3" else "Baixando MP4")
            .setContentText(text)
            .setProgress(100, task.progress.toInt(), indeterminate)
            .setContentIntent(openApp(context))
            .addAction(0, "Cancelar", cancel)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()
    }

    fun finished(context: Context, task: Task) {
        val builder = NotificationCompat.Builder(context, CH_DONE)
            .setAutoCancel(true)
            .setContentTitle(if (task.state == State.DONE) "Download concluído" else "Falha no download")
        if (task.state == State.DONE && task.uri != null) {
            val uri = Uri.parse(task.uri)
            builder.setSmallIcon(R.drawable.ic_stat_download)
                .setContentText("${task.title} · ${task.folder}")
                .setStyle(NotificationCompat.BigTextStyle().bigText("${task.title}\nSalvo em ${task.folder}"))
                .setContentIntent(activity(context, task.id.hashCode(), Files.viewIntent(context, uri, task.kind)))
                .addAction(0, "Compartilhar", activity(context, task.id.hashCode() + 1, Files.shareIntent(context, uri, task.kind)))
        } else {
            builder.setSmallIcon(android.R.drawable.stat_notify_error)
                .setContentText(task.message ?: "Erro desconhecido")
                .setStyle(NotificationCompat.BigTextStyle().bigText(task.message ?: "Erro desconhecido"))
                .setContentIntent(openApp(context))
        }
        notify(context, task.id.hashCode(), builder.build())
    }
}
