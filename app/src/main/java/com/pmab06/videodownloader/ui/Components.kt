package com.pmab06.videodownloader.ui

import android.text.format.DateUtils
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pmab06.videodownloader.Kind
import com.pmab06.videodownloader.Quality
import com.pmab06.videodownloader.State
import com.pmab06.videodownloader.Task

@Composable
fun LinkField(
    value: String,
    onValueChange: (String) -> Unit,
    onPaste: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        placeholder = { Text("Cole ou copie um link de vídeo") },
        leadingIcon = { Icon(AppIcons.Link, null, tint = MaterialTheme.colorScheme.primary) },
        trailingIcon = {
            if (value.isEmpty()) {
                IconButton(onClick = onPaste) { Icon(AppIcons.Paste, "Colar") }
            } else {
                IconButton(onClick = { onValueChange("") }) { Icon(AppIcons.Close, "Limpar") }
            }
        },
        singleLine = true,
        shape = MaterialTheme.shapes.large,
        colors = TextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
        ),
    )
}

@Composable
fun QualityChips(selected: Quality, onSelect: (Quality) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Quality.entries.forEach { quality ->
            FilterChip(
                selected = quality == selected,
                onClick = { onSelect(quality) },
                label = { Text(quality.label) },
                leadingIcon = if (quality == selected) {
                    { Icon(AppIcons.Check, null, Modifier.size(FilterChipDefaults.IconSize)) }
                } else null,
                shape = CircleShape,
            )
        }
    }
}

/** Os dois botões grandes: MP4 com o degradê da marca e MP3 em violeta. */
@Composable
fun FormatButtons(onDownload: (Kind) -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        FormatButton(
            title = "MP4",
            subtitle = "Vídeo",
            icon = AppIcons.Movie,
            background = BrandGradient,
            content = Color.White,
            enabled = enabled,
            onClick = { onDownload(Kind.VIDEO) },
            modifier = Modifier.weight(1f),
        )
        FormatButton(
            title = "MP3",
            subtitle = "Áudio",
            icon = AppIcons.Music,
            background = Brush.linearGradient(
                listOf(MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.colorScheme.tertiaryContainer)
            ),
            content = MaterialTheme.colorScheme.onTertiaryContainer,
            enabled = enabled,
            onClick = { onDownload(Kind.AUDIO) },
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun FormatButton(
    title: String,
    subtitle: String,
    icon: ImageVector,
    background: Brush,
    content: Color,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier
            .clip(MaterialTheme.shapes.large)
            .background(background)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(42.dp).clip(CircleShape).background(content.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, null, tint = content, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleLarge, color = content)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = content.copy(alpha = 0.8f))
            }
        }
    }
}

@Composable
fun KindBadge(kind: Kind, state: State, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val (bg, fg) = when {
        state == State.FAILED -> colors.errorContainer to colors.onErrorContainer
        kind == Kind.AUDIO -> colors.tertiaryContainer to colors.onTertiaryContainer
        else -> colors.primaryContainer to colors.onPrimaryContainer
    }
    Box(modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(bg), contentAlignment = Alignment.Center) {
        Icon(
            when {
                state == State.FAILED -> AppIcons.Error
                kind == Kind.AUDIO -> AppIcons.Music
                else -> AppIcons.Movie
            },
            null, tint = fg, modifier = Modifier.size(22.dp),
        )
    }
}

@Composable
fun TaskCard(
    task: Task,
    onOpen: () -> Unit,
    onShare: () -> Unit,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
    onRemove: () -> Unit,
    onLogin: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val format = if (task.kind == Kind.AUDIO) "MP3" else "MP4"
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        onClick = { if (task.state == State.DONE) onOpen() },
    ) {
        Column(Modifier.padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp).animateContentSize()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                KindBadge(task.kind, task.state)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        task.title ?: task.url.removePrefix("https://").removePrefix("www."),
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        subtitle(task, format),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (task.state == State.FAILED) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                when (task.state) {
                    State.DONE -> IconButton(onClick = onShare) { Icon(AppIcons.Share, "Compartilhar") }
                    State.FAILED, State.CANCELED -> {
                        IconButton(onClick = onRetry) { Icon(AppIcons.Refresh, "Tentar de novo") }
                        IconButton(onClick = onRemove) { Icon(AppIcons.Close, "Remover") }
                    }
                    else -> IconButton(onClick = onCancel) { Icon(AppIcons.Close, "Cancelar") }
                }
            }
            val loginSite = task.loginSite
            if (task.state == State.FAILED && loginSite != null) {
                FilledTonalButton(
                    onClick = onLogin,
                    modifier = Modifier.padding(start = 56.dp, top = 8.dp),
                ) { Text("Entrar no ${loginSite.label}") }
            }
            if (task.state.active) {
                Spacer(Modifier.height(10.dp))
                val progressModifier = Modifier.fillMaxWidth().padding(end = 8.dp).height(6.dp).clip(CircleShape)
                if (task.state == State.DOWNLOADING && task.progress > 0f) {
                    val animated by animateFloatAsState(task.progress / 100f, label = "progress")
                    LinearProgressIndicator(
                        progress = { animated },
                        modifier = progressModifier,
                        strokeCap = StrokeCap.Round,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    )
                } else {
                    LinearProgressIndicator(
                        modifier = progressModifier,
                        strokeCap = StrokeCap.Round,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    )
                }
            }
        }
    }
}

private fun subtitle(task: Task, format: String): String = when (task.state) {
    State.QUEUED -> "$format · Na fila"
    State.PREPARING -> "$format · Preparando…"
    State.DOWNLOADING -> "$format · ${task.progress.toInt()}%"
    State.PROCESSING -> if (task.kind == Kind.AUDIO) "Convertendo para MP3…" else "Finalizando o vídeo…"
    State.DONE -> "$format · ${task.folder ?: ""} · ${DateUtils.getRelativeTimeSpanString(task.time)}"
    State.FAILED -> task.message ?: "Falhou"
    State.CANCELED -> "Cancelado"
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(),
        style = SectionLabel,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier.padding(bottom = 8.dp),
    )
}
