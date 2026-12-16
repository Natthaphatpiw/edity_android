package com.edity.app.editor.engine

import com.edity.app.core.generated.MediaAsset
import org.junit.Assert.*
import org.junit.Test

class TimelineOpsTest {
    private val asset = MediaAsset(id = "video", kind = "video", duration = 10.0, hasAudio = true)
    private val project = TimelineOps.create().let { p ->
        val clip = TimelineOps.videoClip(asset, 0.0, 1.0, 5.0).copy(id = "main", trackId = p.main.id)
        p.copy(assets = listOf(asset), clips = listOf(clip))
    }

    @Test fun frameBoundariesPreserveDurationAndSourcePosition() {
        for (fps in listOf(24, 30, 60)) {
            val source = project.copy(fps = fps.toDouble())
            for (frame in 2 until 4 * fps - 1) {
                val at = frame.toDouble() / fps
                val cut = TimelineOps.split(source, "main", at)
                val left = requireNotNull(cut.project.clip(cut.left))
                val right = requireNotNull(cut.project.clip(cut.right))
                assertEquals(at, left.end, 1e-9)
                assertEquals(at, right.start, 1e-9)
                assertEquals(1 + at, right.from, 1e-9)
                assertEquals(4.0, right.end, 1e-9)
            }
        }
    }

    @Test fun splitAtEdgeDoesNotDuplicateClip() {
        for (at in listOf(0.0, 4.0)) {
            val cut = TimelineOps.split(project, "main", at)
            assertNull(cut.right)
            assertEquals(project, cut.project)
        }
    }

    @Test fun changesToSpeedMoveTheSourceCut() {
        val fast = project.copy(clips = listOf(project.clips.single().copy(speed = 2.0)))
        val cut = TimelineOps.split(fast, "main", 1.25)
        assertEquals(3.5, requireNotNull(cut.project.clip(cut.right)).from, 1e-9)
    }

    @Test fun trimmingCannotReadPastMediaEnd() {
        val trimmed = TimelineOps.trimEnd(project, "main", 20.0)
        assertEquals(9.0, trimmed.clips.single().duration, 1e-9)
    }

    @Test fun exportSizesAreEven() {
        for (edge in listOf(180, 480, 720, 1080)) {
            val (w, h) = sizeOf(project.aspectRatio, edge)
            assertEquals(0, w % 2)
            assertEquals(0, h % 2)
            assertTrue(h > w)
        }
    }
}
