package com.motioneditor.app.engine

import com.motioneditor.app.model.ClipType
import com.motioneditor.app.model.EditorProject
import com.motioneditor.app.model.Keyframe
import com.motioneditor.app.model.SplitMode
import com.motioneditor.app.model.TimelineClip
import java.util.UUID

/**
 * Pure state operations for editing clips on the timeline.
 * Keeping these pure makes undo/redo and future FFmpeg export straightforward.
 */
object EditorOperations {

    fun splitClip(
        project: EditorProject,
        clipId: String,
        mode: SplitMode
    ): EditorProject {
        val target = project.clips.find { it.id == clipId } ?: return project
        val updatedClips = when (mode) {
            SplitMode.TIME -> {
                val splitPoint = project.playheadMs.coerceIn(target.startMs + 200L, target.endMs - 200L)
                if (target.durationMs < 500L) return project
                val firstDuration = splitPoint - target.startMs
                val secondDuration = target.endMs - splitPoint

                val first = target.copy(
                    durationMs = firstDuration,
                    trimEndMs = target.trimStartMs + firstDuration
                )
                val second = target.copy(
                    id = UUID.randomUUID().toString(),
                    name = "${target.name} (2)",
                    startMs = splitPoint,
                    durationMs = secondDuration,
                    trimStartMs = target.trimStartMs + firstDuration
                )
                project.clips.flatMap { if (it.id == clipId) listOf(first, second) else listOf(it) }
            }

            SplitMode.HORIZONTAL -> {
                val top = target.copy(
                    name = "${target.name} [Верх]",
                    offsetY = -0.25f,
                    scale = (target.scale * 0.55f).coerceAtLeast(0.3f)
                )
                val bottom = target.copy(
                    id = UUID.randomUUID().toString(),
                    name = "${target.name} [Низ]",
                    offsetY = 0.25f,
                    scale = (target.scale * 0.55f).coerceAtLeast(0.3f)
                )
                project.clips.flatMap { if (it.id == clipId) listOf(top, bottom) else listOf(it) }
            }

            SplitMode.VERTICAL -> {
                val left = target.copy(
                    name = "${target.name} [Лев]",
                    offsetX = -0.25f,
                    scale = (target.scale * 0.55f).coerceAtLeast(0.3f)
                )
                val right = target.copy(
                    id = UUID.randomUUID().toString(),
                    name = "${target.name} [Прав]",
                    offsetX = 0.25f,
                    scale = (target.scale * 0.55f).coerceAtLeast(0.3f)
                )
                project.clips.flatMap { if (it.id == clipId) listOf(left, right) else listOf(it) }
            }
        }
        return project.copy(clips = updatedClips)
    }

    fun updateClip(
        project: EditorProject,
        clipId: String,
        transform: (TimelineClip) -> TimelineClip
    ): EditorProject = project.copy(
        clips = project.clips.map { if (it.id == clipId) transform(it) else it }
    )

    fun addKeyframeAtPlayhead(project: EditorProject, clipId: String): EditorProject =
        updateClip(project, clipId) { clip ->
            val relTime = (project.playheadMs - clip.startMs).coerceIn(0L, clip.durationMs)
            val newKf = Keyframe(
                timeMs = relTime,
                offsetX = clip.offsetX,
                offsetY = clip.offsetY,
                scale = clip.scale,
                rotationDeg = clip.rotationDeg,
                alpha = clip.alpha
            )
            clip.copy(keyframes = (clip.keyframes + newKf).sortedBy { it.timeMs })
        }

    fun deleteClip(project: EditorProject, clipId: String): EditorProject =
        project.copy(
            clips = project.clips.filterNot { it.id == clipId },
            selectedClipId = if (project.selectedClipId == clipId) null else project.selectedClipId
        )

    fun duplicateClip(project: EditorProject, clipId: String): EditorProject {
        val target = project.clips.find { it.id == clipId } ?: return project
        val copy = target.copy(
            id = UUID.randomUUID().toString(),
            name = "${target.name} (копия)",
            startMs = target.startMs + 500L
        )
        return project.copy(clips = project.clips + copy, selectedClipId = copy.id)
    }

    fun addTextClip(project: EditorProject, text: String = "Новый текст"): EditorProject {
        val clip = TimelineClip(
            name = "Текст",
            type = ClipType.TEXT,
            textContent = text,
            startMs = project.playheadMs,
            durationMs = 3000L,
            trimEndMs = 3000L,
            accentColorHex = 0xFF00CEC9
        )
        return project.copy(clips = project.clips + clip, selectedClipId = clip.id)
    }

    /**
     * Generates a readable FFmpeg filter_complex preview for the current project
     * (used as the foundation for the native export engine in the next milestone).
     */
    fun buildFfmpegCommandSummary(project: EditorProject): String {
        val chromaClips = project.clips.filter { it.chromaKey.enabled }
        val size = project.exportSettings.sizeLabel(project.aspectRatio)
        val fps = project.exportSettings.fps.value
        val crf = project.exportSettings.quality.crf
        val bitrate = project.exportSettings.quality.bitrateMbps
        val chromaInfo = if (chromaClips.isEmpty()) {
            "none"
        } else {
            chromaClips.joinToString { c ->
                "chromakey=0x${c.chromaKey.keyColorHex.toString(16).takeLast(6)}:" +
                    "${"%.2f".format(c.chromaKey.similarity)}:${"%.2f".format(c.chromaKey.smoothness)}"
            }
        }
        return "ffmpeg -s $size -r $fps -b:v ${bitrate}M -crf $crf -clips ${project.clips.size} -chromakey [$chromaInfo] -c:v libx264 output.mp4"
    }
}
