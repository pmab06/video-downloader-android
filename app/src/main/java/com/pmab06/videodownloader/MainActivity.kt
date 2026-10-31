package com.pmab06.videodownloader

import android.Manifest
import android.app.StatusBarManager
import android.content.ComponentName
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import com.pmab06.videodownloader.ui.MainScreen
import com.pmab06.videodownloader.ui.VDTheme

class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()

    private val notificationPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted && vm.shortcut) Notifications.showShortcut(this)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            VDTheme {
                MainScreen(
                    vm,
                    canAddTile = Build.VERSION.SDK_INT >= 33,
                    onAddTile = ::requestTile,
                    onLogin = { site -> startActivity(LoginActivity.intent(this, site)) },
                )
            }
        }
        askNotificationPermission()
    }

    override fun onResume() {
        super.onResume()
        vm.refreshAccounts()
    }

    // Igual ao app de Windows: ao voltar para o app, um link de vídeo novo é colado sozinho.
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus && vm.autoPaste) {
            Clipboard.readVideoUrl(this, onlyNew = true)?.let(vm::onClipboardLink)
        }
    }

    private fun askNotificationPermission() {
        if (Build.VERSION.SDK_INT < 33 || Notifications.canNotify(this)) return
        val settings = Settings(this)
        if (settings.askedNotifications) return
        settings.askedNotifications = true
        notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    private fun requestTile() {
        if (Build.VERSION.SDK_INT < 33) return
        getSystemService(StatusBarManager::class.java).requestAddTileService(
            ComponentName(this, ClipTileService::class.java),
            getString(R.string.tile_label),
            Icon.createWithResource(this, R.drawable.ic_stat_download),
            mainExecutor,
        ) { result ->
            val text = when (result) {
                StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED -> "Bloco adicionado"
                StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED -> "O bloco já está nas configurações rápidas"
                StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_NOT_ADDED -> null
                else -> "Adicione manualmente: edite as configurações rápidas e arraste \"Baixar link\""
            }
            text?.let { Toast.makeText(this, it, Toast.LENGTH_SHORT).show() }
        }
    }
}
