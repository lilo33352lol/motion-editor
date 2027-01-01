package com.motioneditor.app.model

import android.net.Uri
import java.util.UUID

/**
 * Aspect ratio presets for horizontal, vertical, and square video editing.
 */
enum class AspectRatioPreset(val label: String, val ratioWidth: Float, val ratioHeight: Float) {
    VERTICAL_9_16("9:16", 9f, 16f),
    HORIZONTAL_16_9("16:9", 16f, 9f),
    SQUARE_1_1("1:1", 1f, 1f),
    PORTRAIT_4_5("4:5", 4f, 5f)
}

enum class ExportResolution(val label: String, val shortSide: Int) {
    SD_480P("480p", 480),
    HD_720P("720p", 720),
    FHD_1080P("1080p", 1080),
    QHD_2K("2K", 1440),
    UHD_4K("4K", 2160)
}

enum class ExportFps(val label: String, val value: Int) {
    FPS_24("24 fps", 24),
    FPS_30("30 fps", 30),
    FPS_60("60 fps", 60),
    FPS_120("120 fps", 120)
}

enum class ExportQuality(val label: String, val bitrateMbps: Int, val crf: Int) {
    LOW("Низкое", 4, 28),
    MEDIUM("Среднее", 10, 23),
    HIGH("Высокое", 20, 18),
    ULTRA("Максимум", 40, 14)
}

data class ExportSettings(
    val resolution: ExportResolution = ExportResolution.FHD_1080P,
    val fps: ExportFps = ExportFps.FPS_60,
    val quality: ExportQuality = ExportQuality.HIGH
) {
    fun sizeLabel(aspectRatio: AspectRatioPreset): String {
        val ratio = aspectRatio.ratioWidth / aspectRatio.ratioHeight
        val (w, h) = if (ratio >= 1f) {
            ((resolution.shortSide * ratio).toInt() / 2 * 2) to resolution.shortSide
        } else {
            resolution.shortSide to ((resolution.shortSide / ratio).toInt() / 2 * 2)
        }
        return "${w}x${h}"
    }
}

enum class ClipType {
    VIDEO,
    IMAGE,
    AUDIO,
    TEXT
}

enum class SplitMode(val label: String) {
    TIME("По времени"),
    HORIZONTAL("По горизонтали"),
    VERTICAL("По вертикали")
}

/**
 * A single keyframe (Alight Motion style) controlling transform/opacity over time.
 */
data class Keyframe(
    val id: String = UUID.randomUUID().toString(),
    val timeMs: Long,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    val scale: Float = 1f,
    val rotationDeg: Float = 0f,
    val alpha: Float = 1f
)

/**
 * Chroma key settings for removing green/blue/custom screen backgrounds.
 */
data class ChromaKeySettings(
    val enabled: Boolean = false,
    val keyColorHex: Long = 0xFF00FF00, // default green screen
    val similarity: Float = 0.35f,      // 0..1
    val smoothness: Float = 0.15f       // 0..1
)

/**
 * Basic color grading filters.
 */
data class ColorFilterSettings(
    val brightness: Float = 0f,   // -1..1
    val contrast: Float = 1f,     // 0.5..2
    val saturation: Float = 1f    // 0..2
)

/**
 * A single track clip on the multi-layer timeline.
 */
data class TimelineClip(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val type: ClipType,
    val uri: Uri? = null,
    val textContent: String? = null,
    val startMs: Long = 0L,
    val durationMs: Long = 5000L,
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = 5000L,
    val flipHorizontal: Boolean = false,
    val flipVertical: Boolean = false,
    val rotationDeg: Float = 0f,
    val scale: Float = 1f,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    val alpha: Float = 1f,
    val volume: Float = 1f,
    val speed: Float = 1f,
    val chromaKey: ChromaKeySettings = ChromaKeySettings(),
    val filter: ColorFilterSettings = ColorFilterSettings(),
    val keyframes: List<Keyframe> = emptyList(),
    val accentColorHex: Long = 0xFF6C5CE7
) {
    val endMs: Long get() = startMs + durationMs
}

/**
 * Root project state for the editor.
 */
data class EditorProject(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "Новый проект",
    val aspectRatio: AspectRatioPreset = AspectRatioPreset.VERTICAL_9_16,
    val exportSettings: ExportSettings = ExportSettings(),
    val clips: List<TimelineClip> = defaultDemoClips(),
    val selectedClipId: String? = null,
    val playheadMs: Long = 0L,
    val isPlaying: Boolean = false
) {
    val totalDurationMs: Long
        get() = (clips.maxOfOrNull { it.endMs } ?: 5000L).coerceAtLeast(1000L)
}

fun defaultDemoClips(): List<TimelineClip> = listOf(
    TimelineClip(
        name = "Видео слой 1",
        type = ClipType.VIDEO,
        startMs = 0L,
        durationMs = 8000L,
        trimEndMs = 8000L,
        accentColorHex = 0xFF6C5CE7
    ),
    TimelineClip(
        name = "Титры (Alight Motion)",
        type = ClipType.TEXT,
        textContent = "MOTION EDITOR",
        startMs = 1000L,
        durationMs = 4500L,
        trimEndMs = 4500L,
        accentColorHex = 0xFF00CEC9
    ),
    TimelineClip(
        name = "Музыкальный бит",
        type = ClipType.AUDIO,
        startMs = 0L,
        durationMs = 8000L,
        trimEndMs = 8000L,
        accentColorHex = 0xFFFD79A8
    )
)
