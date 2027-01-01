package com.motioneditor.app.ui

import android.net.Uri
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AudioFile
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
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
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
    val context = LocalContext.current
    var project by remember { mutableStateOf(EditorProject()) }
    var activeTab by remember { mutableStateOf(InspectorTab.NONE) }
    var showExportDialog by remember { mutableStateOf(false) }

    val selectedClip = project.clips.find { it.id == project.selectedClipId }

    // Real ExoPlayer instances for video and audio playback
    val videoPlayer = remember {
        ExoPlayer.Builder(context).build().apply {
            repeatMode = Player.REPEAT_MODE_OFF
        }
    }
    val audioPlayer = remember {
        ExoPlayer.Builder(context).build().apply {
            repeatMode = Player.REPEAT_MODE_OFF
        }
    }

    var currentVideoUri by remember { mutableStateOf<Uri?>(null) }
    var currentAudioUri by remember { mutableStateOf<Uri?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            videoPlayer.release()
            audioPlayer.release()
        }
    }

    // Active clips with real media URIs at the current playhead
    val activeVideoClip = project.clips.firstOrNull {
        it.type == ClipType.VIDEO && it.uri != null && project.playheadMs in it.startMs..it.endMs
    } ?: project.clips.firstOrNull { it.type == ClipType.VIDEO && it.uri != null }

    val activeAudioClip = project.clips.firstOrNull {
        it.type == ClipType.AUDIO && it.uri != null && project.playheadMs in it.startMs..it.endMs
    } ?: project.clips.firstOrNull { it.type == ClipType.AUDIO && it.uri != null }

    // Load video URI into ExoPlayer whenever it changes
    LaunchedEffect(activeVideoClip?.uri) {
        val uri = activeVideoClip?.uri
        if (uri != currentVideoUri) {
            currentVideoUri = uri
            if (uri != null) {
                videoPlayer.setMediaItem(MediaItem.fromUri(uri))
                videoPlayer.prepare()
                val relPos = (project.playheadMs - (activeVideoClip?.startMs ?: 0L)).coerceAtLeast(0L)
                videoPlayer.seekTo(relPos)
                videoPlayer.playWhenReady = project.isPlaying
            } else {
                videoPlayer.stop()
                videoPlayer.clearMediaItems()
            }
        }
    }

    // Load audio URI into ExoPlayer whenever it changes
    LaunchedEffect(activeAudioClip?.uri) {
        val uri = activeAudioClip?.uri
        if (uri != currentAudioUri) {
            currentAudioUri = uri
            if (uri != null) {
                audioPlayer.setMediaItem(MediaItem.fromUri(uri))
                audioPlayer.prepare()
                val relPos = (project.playheadMs - (activeAudioClip?.startMs ?: 0L)).coerceAtLeast(0L)
                audioPlayer.seekTo(relPos)
                audioPlayer.playWhenReady = project.isPlaying
            } else {
                audioPlayer.stop()
                audioPlayer.clearMediaItems()
            }
        }
    }

    // Sync play/pause & volume with ExoPlayers
    LaunchedEffect(project.isPlaying, activeVideoClip?.volume, activeAudioClip?.volume) {
        videoPlayer.volume = activeVideoClip?.volume ?: 1f
        audioPlayer.volume = activeAudioClip?.volume ?: 1f
        videoPlayer.playWhenReady = project.isPlaying && activeVideoClip?.uri != null
        audioPlayer.playWhenReady = project.isPlaying && activeAudioClip?.uri != null
    }

    // Video picker
    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            val newClip = TimelineClip(
                name = uri.lastPathSegment?.takeLast(18) ?: "Видео",
                type = ClipType.VIDEO,
                uri = uri,
                startMs = 0L,
                durationMs = 15000L,
                trimEndMs = 15000L,
                accentColorHex = 0xFF6C5CE7
            )
            // Replace demo video placeholder on first real import
            val cleaned = project.clips.filterNot { it.type == ClipType.VIDEO && it.uri == null }
            project = project.copy(
                clips = listOf(newClip) + cleaned,
                selectedClipId = newClip.id,
                playheadMs = 0L,
                isPlaying = true
            )
        }
    }

    // Audio picker
    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            val newClip = TimelineClip(
                name = uri.lastPathSegment?.takeLast(18) ?: "Музыка",
                type = ClipType.AUDIO,
                uri = uri,
                startMs = 0L,
                durationMs = 15000L,
                trimEndMs = 15000L,
                accentColorHex = 0xFFFD79A8
            )
            // Replace demo audio placeholder on first real import
            val cleaned = project.clips.filterNot { it.type == ClipType.AUDIO && it.uri == null }
            project = project.copy(
                clips = cleaned + newClip,
                selectedClipId = newClip.id
            )
        }
    }

    // Sync playhead from real player when playing
    LaunchedEffect(project.isPlaying) {
        while (project.isPlaying) {
            delay(50L)
            val playerDuration = maxOf(
                videoPlayer.duration.takeIf { it > 0 } ?: 0L,
                audioPlayer.duration.takeIf { it > 0 } ?: 0L
            )
            val next = if (activeVideoClip?.uri != null && videoPlayer.duration > 0) {
                activeVideoClip.startMs + videoPlayer.currentPosition
            } else if (activeAudioClip?.uri != null && audioPlayer.duration > 0) {
                activeAudioClip.startMs + audioPlayer.currentPosition
            } else {
                project.playheadMs + 50L
            }

            val maxDuration = maxOf(project.totalDurationMs, playerDuration)
            project = if (next >= maxDuration) {
                videoPlayer.seekTo(0L)
                audioPlayer.seekTo(0L)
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

        // Preview Stage (real ExoPlayer video + overlays)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(12.dp),
            contentAlignment = Alignment.Center
        ) {
            PreviewCanvas(
                project = project,
                videoPlayer = videoPlayer,
                activeVideoClip = activeVideoClip,
                onImportVideoClick = { videoPicker.launch("video/*") },
                modifier = Modifier
                    .aspectRatio(project.aspectRatio.ratioWidth / project.aspectRatio.ratioHeight)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF0A0A0F))
                    .border(1.dp, Color(0xFF2B2B3D), RoundedCornerShape(14.dp))
            )
        }

        // Playback Controls & Quick Import Actions
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(BgSurface)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "${formatTime(project.playheadMs)} / ${formatTime(project.totalDurationMs)}",
                color = TextSecondary,
                fontSize = 11.sp
            )

            IconButton(onClick = { project = project.copy(isPlaying = !project.isPlaying) }) {
                Icon(
                    imageVector = if (project.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = "Play/Pause",
                    tint = TextPrimary,
                    modifier = Modifier.size(30.dp)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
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
                        fontSize = 13.sp
                    )
                }
                IconButton(onClick = { videoPicker.launch("video/*") }) {
                    Icon(Icons.Default.VideoLibrary, contentDescription = "Видео", tint = AccentPurple)
                }
                IconButton(onClick = { audioPicker.launch("audio/*") }) {
                    Icon(Icons.Default.AudioFile, contentDescription = "Музыка", tint = AccentPink)
                }
                IconButton(onClick = { project = EditorOperations.addTextClip(project) }) {
                    Icon(Icons.Default.TextFields, contentDescription = "Текст", tint = AccentCyan)
                }
            }
        }

        // Playhead Scrubber (actually seeks both video & audio players!)
        Slider(
            value = project.playheadMs.toFloat().coerceIn(0f, project.totalDurationMs.toFloat()),
            onValueChange = { newValue ->
                val pos = newValue.toLong()
                project = project.copy(playheadMs = pos, isPlaying = false)
                activeVideoClip?.let {
                    videoPlayer.seekTo((pos - it.startMs).coerceAtLeast(0L))
                }
                activeAudioClip?.let {
                    audioPlayer.seekTo((pos - it.startMs).coerceAtLeast(0L))
                }
            },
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
                        "Видео и музыка уже проигрываются в реальном времени через Media3 ExoPlayer.",
                        color = AccentGreen,
                        fontSize = 12.sp
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showExportDialog = false }) {
                    Text("Ок", color = AccentCyan)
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

@OptIn(UnstableApi::class)
@Composable
private fun PreviewCanvas(
    project: EditorProject,
    videoPlayer: ExoPlayer,
    activeVideoClip: TimelineClip?,
    onImportVideoClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeTextClips = project.clips.filter {
        it.type == ClipType.TEXT && project.playheadMs in it.startMs..it.endMs
    }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        if (activeVideoClip?.uri != null) {
            // REAL ExoPlayer Video Surface with live transforms
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        useController = false
                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                        player = videoPlayer
                        layoutParams = FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                    }
                },
                update = { view ->
                    if (view.player !== videoPlayer) {
                        view.player = videoPlayer
                    }
                },
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = activeVideoClip.scale * if (activeVideoClip.flipHorizontal) -1f else 1f
                        scaleY = activeVideoClip.scale * if (activeVideoClip.flipVertical) -1f else 1f
                        rotationZ = activeVideoClip.rotationDeg
                        translationX = activeVideoClip.offsetX * 260f
                        translationY = activeVideoClip.offsetY * 260f
                    }
                    .alpha(activeVideoClip.alpha)
            )

            // Live brightness tint overlay
            val b = activeVideoClip.filter.brightness
            if (b != 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(if (b > 0f) Color.White.copy(alpha = (b * 0.4f).coerceIn(0f, 0.5f)) else Color.Black.copy(alpha = (-b * 0.5f).coerceIn(0f, 0.6f)))
                )
            }

            if (activeVideoClip.chromaKey.enabled) {
                Text(
                    text = "Хромакей ON",
                    color = AccentGreen,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.Black.copy(alpha = 0.65f))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        } else {
            // Empty state prompting the user to pick a real video file
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.clickable { onImportVideoClick() }
            ) {
                Icon(
                    imageVector = Icons.Default.VideoLibrary,
                    contentDescription = "Открыть видео",
                    tint = AccentPurple,
                    modifier = Modifier.size(48.dp)
                )
                Text("Нажми, чтобы открыть видео", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Text("Поддерживаются MP4, MKV, MOV + музыка MP3/M4A", color = TextSecondary, fontSize = 11.sp)
            }
        }

        // Active text overlays on top of the real video
        activeTextClips.forEach { clip ->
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
                    .clip(RoundedCornerShape(6.dp))
                    .border(
                        width = if (isSelected) 2.dp else 0.dp,
                        color = if (isSelected) AccentCyan else Color.Transparent,
                        shape = RoundedCornerShape(6.dp)
                    )
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = clip.textContent ?: clip.name,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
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
                if (clip.type == ClipType.VIDEO || clip.type == ClipType.AUDIO) {
                    LabeledSlider("Громкость: ${(clip.volume * 100).toInt()}%", clip.volume, 0f..1f) { v ->
                        onUpdateClip { it.copy(volume = v) }
                    }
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
