package com.pmab06.videodownloader.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pmab06.videodownloader.Cookies
import com.pmab06.videodownloader.Folders
import com.pmab06.videodownloader.Kind
import com.pmab06.videodownloader.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    vm: MainViewModel,
    canAddTile: Boolean,
    onAddTile: () -> Unit,
    onLogin: (Cookies.Site) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 16.dp)
        ) {
            Text("Configurações", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(20.dp))

            SectionTitle("Links copiados")
            Card {
                SwitchRow(
                    title = "Colar automaticamente",
                    subtitle = "Ao abrir o app, cola o link de vídeo que você copiou",
                    checked = vm.autoPaste,
                    onChange = vm::changeAutoPaste,
                )
                SwitchRow(
                    title = "Atalho na notificação",
                    subtitle = "Baixe o link copiado com um toque, sem abrir o app. Não fica nada rodando.",
                    checked = vm.shortcut,
                    onChange = vm::changeShortcut,
                )
                if (canAddTile) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Bloco nas configurações rápidas", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                "Puxe a barra de notificações e toque em \"Baixar link\"",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        FilledTonalButton(onClick = onAddTile) { Text("Adicionar") }
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
            SectionTitle("Contas")
            Card {
                Cookies.Site.entries.forEach { site ->
                    val connected = site in vm.loggedIn
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(site.label, style = MaterialTheme.typography.bodyLarge)
                            Text(
                                if (connected) "Conectado: vídeos que pedem login funcionam"
                                else "Necessário para reels e posts que pedem login",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        if (connected) {
                            OutlinedButton(onClick = { vm.logout(site) }) { Text("Sair") }
                        } else {
                            FilledTonalButton(onClick = { onLogin(site) }) { Text("Entrar") }
                        }
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
            SectionTitle("Pastas")
            Card {
                FolderEditor(
                    title = "Vídeos (MP4)",
                    kind = Kind.VIDEO,
                    roots = Folders.VIDEO_ROOTS,
                    current = vm.folders.getValue(Kind.VIDEO),
                    onChange = { root, name -> vm.setFolder(Kind.VIDEO, root, name) },
                )
                FolderEditor(
                    title = "Áudios (MP3)",
                    kind = Kind.AUDIO,
                    roots = Folders.AUDIO_ROOTS,
                    current = vm.folders.getValue(Kind.AUDIO),
                    onChange = { root, name -> vm.setFolder(Kind.AUDIO, root, name) },
                )
            }

            Spacer(Modifier.height(24.dp))
            SectionTitle("yt-dlp")
            Card {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Versão ${vm.ytdlpVersion ?: "embutida"}", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            "Se algum site parar de funcionar, atualize",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    FilledTonalButton(onClick = vm::updateYtDlp, enabled = !vm.updating) {
                        if (vm.updating) {
                            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(AppIcons.Refresh, null, Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(8.dp))
                        Text("Atualizar")
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
            Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.secondaryContainer) {
                Row(Modifier.padding(16.dp)) {
                    Icon(AppIcons.Info, null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(12.dp))
                    Text(
                        "Desde o Android 10, só o app que está na tela pode ler a área de transferência. " +
                            "Por isso, em vez de vigiar em segundo plano, o link é lido na hora em que você " +
                            "abre o app, toca no atalho da notificação ou no bloco, ou compartilha o vídeo.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
            }
        }
    }
}

@Composable
private fun Card(content: @Composable () -> Unit) {
    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Column { content() }
    }
}

@Composable
private fun SwitchRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun FolderEditor(
    title: String,
    kind: Kind,
    roots: List<String>,
    current: Pair<String, String>,
    onChange: (String, String) -> Unit,
) {
    val (root, name) = current
    // O nome salvo é limpo (sem espaços nas pontas); o rascunho guarda o que está sendo digitado.
    var draft by remember(kind) { mutableStateOf(name) }
    Column(Modifier.padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                if (kind == Kind.AUDIO) AppIcons.Music else AppIcons.Movie, null,
                tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(title, style = MaterialTheme.typography.titleSmall)
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            roots.forEach { option ->
                FilterChip(
                    selected = option == root,
                    onClick = { onChange(option, draft) },
                    label = { Text(option) },
                    shape = CircleShape,
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(
            value = draft,
            onValueChange = {
                draft = it
                if (it.isNotBlank()) onChange(root, it)
            },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            leadingIcon = { Icon(AppIcons.Folder, null) },
            prefix = { Text("$root/") },
            shape = MaterialTheme.shapes.small,
        )
    }
}
