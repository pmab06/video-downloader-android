package com.pmab06.videodownloader

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Recoloca o atalho na notificação depois de reiniciar o celular ou atualizar o app. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // A classe App já faz isso ao subir o processo; aqui só garantimos que o processo suba.
        if (Settings(context).shortcutNotification) Notifications.showShortcut(context)
    }
}
