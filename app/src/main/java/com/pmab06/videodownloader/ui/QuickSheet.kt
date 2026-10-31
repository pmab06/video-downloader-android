package com.pmab06.videodownloader.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.pmab06.videodownloader.Kind
import com.pmab06.videodownloader.Quality

/**
 * Folha que aparece por cima de qualquer app: mostra o link (compartilhado ou copiado)
 * e os botões MP4/MP3. Nada é baixado sem o usuário tocar em um deles.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickSheet(
    link: String?,
    loading: Boolean,
    initialQuality: Quality,
    onPaste: () -> Unit,
    onDownload: (url: String, kind: Kind, quality: Quality) -> Unit,
    onDismiss: () -> Unit,
) {
    var url by remember { mutableStateOf(link.orEmpty()) }
    var quality by remember { mutableStateOf(initialQuality) }
    LaunchedEffect(link) { if (link != null) url = link }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            Modifier
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .imePadding()
                .padding(bottom = 20.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(40.dp).clip(CircleShape).background(BrandGradient),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(AppIcons.Download, null, tint = Color.White, modifier = Modifier.size(22.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("Baixar vídeo", style = MaterialTheme.typography.titleLarge)
                    Text(
                        when {
                            loading -> "Lendo o link copiado…"
                            link != null -> "Escolha o formato"
                            else -> "Nenhum link de vídeo copiado. Cole um abaixo."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(18.dp))
            if (loading) {
                LinearProgressIndicator(Modifier.fillMaxWidth().clip(CircleShape))
                Spacer(Modifier.height(18.dp))
            }
            LinkField(value = url, onValueChange = { url = it }, onPaste = onPaste)
            Spacer(Modifier.height(16.dp))
            QualityChips(quality, { quality = it })
            Spacer(Modifier.height(16.dp))
            FormatButtons(
                onDownload = { kind -> onDownload(url.trim(), kind, quality) },
                enabled = url.isNotBlank(),
            )
        }
    }
}
