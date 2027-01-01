package com.motioneditor.app.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.motioneditor.app.engine.EditorOperations
import com.motioneditor.app.model.AspectRatioPreset
import com.motioneditor.app.model.ClipType
import com.motioneditor.app.model.EditorProject
import com.motioneditor.app.model.SplitMode
import com.motioneditor.app.model.TimelineClip
import com.motioneditor.app.ui.theme.AccentCyan
import com.motioneditor.app.ui.theme.AccentGreen
import com.motioneditor.app.ui.theme.AccentPink
import com.motioneditor.app.ui.theme.AccentPurple
import com.motioneditor.app.ui.theme.BgDeep
import com.motioneditor.app.ui.theme.BgElevated
import com.motioneditor.app.ui.theme.BgSurface
import com.motioneditor.app.ui.theme.TextPrimary
import com.motioneditor.app.ui.theme.TextSecondary
import kotlinx.coroutines.delay

private enum class InspectorTab(val label: String) {
    NONE(""),
    SPLIT("Разрез"),
    TRANSFORM("Трансформ"),
    CHROMA("Хромакей"),
    FILTERS("Фильтры")
}

@Composable
fun EditorScreen() {
    var project by remember { mutableStateOf(EditorProject()) }
    var activeTab by remember { mutableStateOf(InspectorTab.NONE) }
    var showExportDialog by remember { mutableStateOf(false) }

    val selectedClip = project.clips.find { it.id == project.selectedClipId }

    val mediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            val newClip = TimelineClip(
                name = uri.lastPathSegment?.takeLast(18) ?: "Видео клип",
                type = ClipType.VIDEO,
                uri = uri,
                startMs = project.playheadMs,
                durationMs = 5000L,
                trimEndMs = 5000L,
                accentColorHex = 0xFF6C5CE7
            )
            project = project.copy(
                clips = project.clips + newClip,
                selectedClipId = newClip.id
            )
        }
    }

    // Simple preview playback ticker
    LaunchedEffect(project.isPlaying) {
        while (project.isPlaying) {
            delay(50L)
            val next = project.playheadMs + 50L
            project = if (next >= project.totalDurationMs) {
                project.copy(playheadMs = 0L, isPlaying = false)
            } else {
                project.copy(playheadMs = next)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgDeep)
    ) {
        // Top Header
        TopEditorBar(
            aspectRatio = project.aspectRatio,
            onCycleAspectRatio = {
                val values = AspectRatioPreset.entries
                val nextIndex = (values.indexOf(project.aspectRatio) + 1) % values.size
                project = project.copy(aspectRatio = values[nextIndex])
            },
            onExportClick = { showExportDialog = true }
        )

        // Preview Stage
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(12.dp),
            contentAlignment = Alignment.Center
        ) {
            PreviewCanvas(
                project = project,
                modifier = Modifier
                    .aspectRatio(project.aspectRatio.ratioWidth / project.aspectRatio.ratioHeight)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF12121A))
                    .border(1.dp, Color(0xFF2B2B3D), RoundedCornerShape(14.dp))
            )
        }

        // Playback Controls & Quick Actions
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(BgSurface)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "${formatTime(project.playheadMs)} / ${formatTime(project.totalDurationMs)}",
                color = TextSecondary,
                fontSize = 12.sp
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { project = project.copy(isPlaying = !project.isPlaying) }) {
                    Icon(
                        imageVector = if (project.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = "Play/Pause",
                        tint = TextPrimary,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(
                    onClick = {
                        selectedClip?.let {
                            project = EditorOperations.addKeyframeAtPlayhead(project, it.id)
                        }
                    },
                    enabled = selectedClip != null
                ) {
                    Text(
                        text = "◆+",
                        color = if (selectedClip != null) AccentCyan else TextSecondary.copy(alpha = 0.4f),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
                IconButton(onClick = { mediaPicker.launch("video/*") }) {
                    Icon(Icons.Default.VideoLibrary, contentDescription = "Import", tint = AccentPurple)
                }
                IconButton(onClick = { project = EditorOperations.addTextClip(project) }) {
                    Icon(Icons.Default.TextFields, contentDescription = "Add Text", tint = AccentCyan)
                }
            }
        }

        // Playhead Scrubber
        Slider(
            value = project.playheadMs.toFloat(),
            onValueChange = { project = project.copy(playheadMs = it.toLong(), isPlaying = false) },
            valueRange = 0f..project.totalDurationMs.toFloat(),
            colors = SliderDefaults.colors(
                thumbColor = AccentCyan,
                activeTrackColor = AccentPurple,
                inactiveTrackColor = BgElevated
            ),
            modifier = Modifier
                .fillMaxWidth()
                .background(BgSurface)
                .padding(horizontal = 16.dp)
        )

        // Multi-Layer Timeline
        TimelineView(
            project = project,
            onSelectClip = { clipId ->
                project = project.copy(selectedClipId = clipId)
            }
        )

        // Expandable Inspector Panel
        if (activeTab != InspectorTab.NONE && selectedClip != null) {
            InspectorPanel(
                tab = activeTab,
                clip = selectedClip,
                onSplit = { mode ->
                    project = EditorOperations.splitClip(project, selectedClip.id, mode)
                },
                onUpdateClip = { transform ->
                    project = EditorOperations.updateClip(project, selectedClip.id, transform)
                }
            )
        }

        // Bottom Editing Toolbar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(BgSurface)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            ToolButton(
                icon = Icons.Default.ContentCut,
                label = "Разрез",
                active = activeTab == InspectorTab.SPLIT,
                enabled = selectedClip != null
            ) {
                activeTab = if (activeTab == InspectorTab.SPLIT) InspectorTab.NONE else InspectorTab.SPLIT
            }
            ToolButton(
                icon = Icons.Default.Flip,
                label = "Трансформ",
                active = activeTab == InspectorTab.TRANSFORM,
                enabled = selectedClip != null
            ) {
                activeTab = if (activeTab == InspectorTab.TRANSFORM) InspectorTab.NONE else InspectorTab.TRANSFORM
            }
            ToolButton(
                icon = Icons.Default.AutoFixHigh,
                label = "Хромакей",
                active = activeTab == InspectorTab.CHROMA,
                enabled = selectedClip != null
            ) {
                activeTab = if (activeTab == InspectorTab.CHROMA) InspectorTab.NONE else InspectorTab.CHROMA
            }
            ToolButton(
                icon = Icons.Default.Tune,
                label = "Фильтры",
                active = activeTab == InspectorTab.FILTERS,
                enabled = selectedClip != null
            ) {
                activeTab = if (activeTab == InspectorTab.FILTERS) InspectorTab.NONE else InspectorTab.FILTERS
            }
            ToolButton(
                icon = Icons.Default.ContentCopy,
                label = "Дубль",
                active = false,
                enabled = selectedClip != null
            ) {
                selectedClip?.let { project = EditorOperations.duplicateClip(project, it.id) }
            }
            ToolButton(
                icon = Icons.Default.Delete,
                label = "Удалить",
                active = false,
                enabled = selectedClip != null
            ) {
                selectedClip?.let {
                    project = EditorOperations.deleteClip(project, it.id)
                    activeTab = InspectorTab.NONE
                }
            }
        }
    }

    if (showExportDialog) {
        val ffmpegCmd = EditorOperations.buildFfmpegCommandSummary(project)
        AlertDialog(
            onDismissRequest = { showExportDialog = false },
            containerColor = BgElevated,
            title = { Text("Экспорт MP4 (FFmpeg)", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Формат: ${project.aspectRatio.label} • Слоёв: ${project.clips.size}",
                        color = TextSecondary,
                        fontSize = 13.sp
                    )
                    Text(
                        "Команда рендера:",
                        color = AccentCyan,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(BgDeep)
                            .padding(10.dp)
                    ) {
                        Text(ffmpegCmd, color = TextPrimary, fontSize = 11.sp)
                    }
                    Text(
                        "В следующей версии подключим встроенный FFmpeg-рендерер для сохранения готового MP4 прямо в галерею.",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showExportDialog = false }) {
                    Text("Понятно", color = AccentCyan)
                }
            }
        )
    }
}

@Composable
private fun TopEditorBar(
    aspectRatio: AspectRatioPreset,
    onCycleAspectRatio: () -> Unit,
    onExportClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(BgSurface)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(AccentPurple)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "MotionEditor",
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            FilterChip(
                selected = false,
                onClick = onCycleAspectRatio,
                label = { Text(aspectRatio.label, fontSize = 12.sp) }
            )
            Button(
                onClick = onExportClick,
                colors = ButtonDefaults.buttonColors(containerColor = AccentPurple),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Экспорт", fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun PreviewCanvas(
    project: EditorProject,
    modifier: Modifier = Modifier
) {
    val activeClips = project.clips.filter { project.playheadMs in it.startMs..it.endMs }
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        if (activeClips.isEmpty()) {
            Text("Нет активных слоёв", color = TextSecondary, fontSize = 12.sp)
        } else {
            activeClips.forEach { clip ->
                val isSelected = clip.id == project.selectedClipId
                Box(
                    modifier = Modifier
                        .graphicsLayer {
                            scaleX = clip.scale * if (clip.flipHorizontal) -1f else 1f
                            scaleY = clip.scale * if (clip.flipVertical) -1f else 1f
                            rotationZ = clip.rotationDeg
                            translationX = clip.offsetX * 260f
                            translationY = clip.offsetY * 260f
                        }
                        .alpha(clip.alpha)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(clip.accentColorHex).copy(alpha = if (clip.type == ClipType.TEXT) 0.15f else 0.35f))
                        .border(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) AccentCyan else Color.White.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(8.dp)
                        )
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (clip.type == ClipType.TEXT) (clip.textContent ?: clip.name) else clip.name,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = if (clip.type == ClipType.TEXT) 16.sp else 13.sp
                        )
                        if (clip.chromaKey.enabled) {
                            Text("Хромакей ON", color = AccentGreen, fontSize = 10.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TimelineView(
    project: EditorProject,
    onSelectClip: (String) -> Unit
) {
    val totalMs = project.totalDurationMs.coerceAtLeast(1000L)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(145.dp)
            .background(BgDeep)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        project.clips.forEach { clip ->
            val isSelected = clip.id == project.selectedClipId
            val startFraction = (clip.startMs.toFloat() / totalMs).coerceIn(0f, 0.9f)
            val widthFraction = (clip.durationMs.toFloat() / totalMs).coerceIn(0.12f, 1f - startFraction)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(BgSurface)
            ) {
                Row(modifier = Modifier.fillMaxSize()) {
                    if (startFraction > 0.01f) {
                        Spacer(modifier = Modifier.weight(startFraction))
                    }
                    Box(
                        modifier = Modifier
                            .weight(widthFraction)
                            .fillMaxSize()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(clip.accentColorHex).copy(alpha = if (isSelected) 0.9f else 0.55f))
                            .border(
                                width = if (isSelected) 2.dp else 0.dp,
                                color = if (isSelected) Color.White else Color.Transparent,
                                shape = RoundedCornerShape(8.dp)
                            )
                            .clickable { onSelectClip(clip.id) }
                            .padding(horizontal = 8.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = clip.name,
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (clip.keyframes.isNotEmpty()) {
                                Text(
                                    text = "◆${clip.keyframes.size}",
                                    color = AccentCyan,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    val rest = (1f - startFraction - widthFraction).coerceAtLeast(0f)
                    if (rest > 0.01f) {
                        Spacer(modifier = Modifier.weight(rest))
                    }
                }
            }
        }
    }
}

@Composable
private fun InspectorPanel(
    tab: InspectorTab,
    clip: TimelineClip,
    onSplit: (SplitMode) -> Unit,
    onUpdateClip: ((TimelineClip) -> TimelineClip) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(BgElevated)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        when (tab) {
            InspectorTab.SPLIT -> {
                Text("Режим разреза", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SplitMode.entries.forEach { mode ->
                        FilterChip(
                            selected = false,
                            onClick = { onSplit(mode) },
                            label = { Text(mode.label, fontSize = 11.sp) }
                        )
                    }
                }
            }

            InspectorTab.TRANSFORM -> {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = clip.flipHorizontal,
                        onClick = { onUpdateClip { it.copy(flipHorizontal = !it.flipHorizontal) } },
                        label = { Text("Отразить H", fontSize = 11.sp) }
                    )
                    FilterChip(
                        selected = clip.flipVertical,
                        onClick = { onUpdateClip { it.copy(flipVertical = !it.flipVertical) } },
                        label = { Text("Отразить V", fontSize = 11.sp) }
                    )
                    FilterChip(
                        selected = false,
                        onClick = { onUpdateClip { it.copy(rotationDeg = (it.rotationDeg + 90f) % 360f) } },
                        label = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.RotateRight, contentDescription = null, modifier = Modifier.size(14.dp))
                                Text(" 90°", fontSize = 11.sp)
                            }
                        }
                    )
                }
                LabeledSlider("Масштаб: ${"%.2f".format(clip.scale)}x", clip.scale, 0.3f..2.2f) { v ->
                    onUpdateClip { it.copy(scale = v) }
                }
                LabeledSlider("Прозрачность: ${(clip.alpha * 100).toInt()}%", clip.alpha, 0.1f..1f) { v ->
                    onUpdateClip { it.copy(alpha = v) }
                }
            }

            InspectorTab.CHROMA -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Хромакей (удаление фона)", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Switch(
                        checked = clip.chromaKey.enabled,
                        onCheckedChange = { enabled ->
                            onUpdateClip { it.copy(chromaKey = it.chromaKey.copy(enabled = enabled)) }
                        }
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = clip.chromaKey.keyColorHex == 0xFF00FF00,
                        onClick = { onUpdateClip { it.copy(chromaKey = it.chromaKey.copy(keyColorHex = 0xFF00FF00)) } },
                        label = { Text("Зелёный", fontSize = 11.sp) }
                    )
                    FilterChip(
                        selected = clip.chromaKey.keyColorHex == 0xFF0000FF,
                        onClick = { onUpdateClip { it.copy(chromaKey = it.chromaKey.copy(keyColorHex = 0xFF0000FF)) } },
                        label = { Text("Синий", fontSize = 11.sp) }
                    )
                }
                LabeledSlider("Чувствительность: ${(clip.chromaKey.similarity * 100).toInt()}%", clip.chromaKey.similarity, 0.05f..0.95f) { v ->
                    onUpdateClip { it.copy(chromaKey = it.chromaKey.copy(similarity = v)) }
                }
                LabeledSlider("Сглаживание: ${(clip.chromaKey.smoothness * 100).toInt()}%", clip.chromaKey.smoothness, 0.0f..0.6f) { v ->
                    onUpdateClip { it.copy(chromaKey = it.chromaKey.copy(smoothness = v)) }
                }
            }

            InspectorTab.FILTERS -> {
                LabeledSlider("Яркость: ${"%.2f".format(clip.filter.brightness)}", clip.filter.brightness, -1f..1f) { v ->
                    onUpdateClip { it.copy(filter = it.filter.copy(brightness = v)) }
                }
                LabeledSlider("Контраст: ${"%.2f".format(clip.filter.contrast)}", clip.filter.contrast, 0.5f..2f) { v ->
                    onUpdateClip { it.copy(filter = it.filter.copy(contrast = v)) }
                }
                LabeledSlider("Насыщенность: ${"%.2f".format(clip.filter.saturation)}", clip.filter.saturation, 0f..2f) { v ->
                    onUpdateClip { it.copy(filter = it.filter.copy(saturation = v)) }
                }
            }

            InspectorTab.NONE -> Unit
        }
    }
}

@Composable
private fun LabeledSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    Column {
        Text(label, color = TextSecondary, fontSize = 11.sp)
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = AccentCyan,
                activeTrackColor = AccentPurple
            ),
            modifier = Modifier.height(26.dp)
        )
    }
}

@Composable
private fun ToolButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (active) AccentPurple.copy(alpha = 0.25f) else Color.Transparent)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = when {
                !enabled -> TextSecondary.copy(alpha = 0.35f)
                active -> AccentCyan
                else -> TextPrimary
            },
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = label,
            color = when {
                !enabled -> TextSecondary.copy(alpha = 0.35f)
                active -> AccentCyan
                else -> TextSecondary
            },
            fontSize = 10.sp
        )
    }
}

private fun formatTime(ms: Long): String {
    val totalSec = ms / 1000
    val min = totalSec / 60
    val sec = totalSec % 60
    val tenths = (ms % 1000) / 100
    return "%02d:%02d.%d".format(min, sec, tenths)
}
