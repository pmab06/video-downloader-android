package com.pmab06.videodownloader

import android.app.Application
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val settings = Settings(app)

    var url by mutableStateOf("")
    var fromClipboard by mutableStateOf(false)
        private set
    var quality by mutableStateOf(settings.quality)
        private set
    var autoPaste by mutableStateOf(settings.autoPaste)
        private set
    var shortcut by mutableStateOf(settings.shortcutNotification)
        private set
    var updating by mutableStateOf(false)
        private set
    var ytdlpVersion by mutableStateOf(Engine.version(app))
        private set
    var folders by mutableStateOf(readFolders())
        private set
    var loggedIn by mutableStateOf(readLogins())
        private set

    val tasks = Downloads.tasks
    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages

    private fun readFolders() = Kind.entries.associateWith { settings.root(it) to settings.folderName(it) }

    private fun readLogins() = Cookies.Site.entries.filter { Cookies.isLoggedIn(getApplication(), it) }.toSet()

    /** Chamado ao voltar para a tela (por exemplo, depois do login). */
    fun refreshAccounts() {
        loggedIn = readLogins()
        ytdlpVersion = Engine.version(getApplication())
    }

    fun logout(site: Cookies.Site) {
        Cookies.logout(getApplication(), site)
        loggedIn = readLogins()
        message("Você saiu do ${site.label}")
    }

    private fun message(text: String) {
        _messages.tryEmit(text)
    }

    fun onClipboardLink(link: String) {
        if (link == url) return
        url = link
        fromClipboard = true
    }

    fun onUrlChange(value: String) {
        url = value
        fromClipboard = false
    }

    fun pasteFromClipboard() {
        val link = Clipboard.readVideoUrl(getApplication(), onlyNew = false, anyUrl = true)
        if (link != null) onClipboardLink(link) else message("Nenhum link na área de transferência")
    }

    fun download(kind: Kind) {
        val link = Links.findAnyUrl(url.trim())
        if (link == null) {
            message(if (url.isBlank()) "Cole um link primeiro" else "Isso não parece um link")
            return
        }
        DownloadService.enqueue(getApplication(), link, kind, quality)
        url = ""
        fromClipboard = false
    }

    fun selectQuality(value: Quality) {
        quality = value
        settings.quality = value
    }

    fun changeAutoPaste(value: Boolean) {
        autoPaste = value
        settings.autoPaste = value
    }

    fun changeShortcut(value: Boolean) {
        shortcut = value
        settings.shortcutNotification = value
        val app = getApplication<Application>()
        if (value) Notifications.showShortcut(app) else Notifications.hideShortcut(app)
    }

    fun setFolder(kind: Kind, root: String, name: String) {
        settings.setFolder(kind, root, name)
        folders = readFolders()
    }

    fun cancel(task: Task) = DownloadService.cancel(getApplication(), task.id)

    fun retry(task: Task) {
        Downloads.remove(getApplication(), task.id)
        DownloadService.enqueue(getApplication(), task.url, task.kind, task.quality)
    }

    fun remove(task: Task) = Downloads.remove(getApplication(), task.id)

    fun clearFinished() = Downloads.clearFinished(getApplication())

    fun open(task: Task) {
        val uri = task.uri?.let(Uri::parse) ?: return
        if (!Files.open(getApplication(), uri, task.kind)) message("O arquivo foi apagado ou movido")
    }

    fun share(task: Task) {
        task.uri?.let { Files.share(getApplication(), Uri.parse(it), task.kind) }
    }

    fun updateYtDlp() {
        if (updating) return
        updating = true
        viewModelScope.launch {
            val text = withContext(Dispatchers.IO) {
                try {
                    val changed = Engine.update(getApplication())
                    val version = Engine.version(getApplication())
                    withContext(Dispatchers.Main) { ytdlpVersion = version }
                    if (changed) "yt-dlp atualizado para $version" else "O yt-dlp já está na versão mais recente"
                } catch (e: Exception) {
                    "Falha ao atualizar: ${e.cause?.message ?: e.message ?: "sem conexão?"}".take(160)
                }
            }
            updating = false
            message(text)
        }
    }
}
