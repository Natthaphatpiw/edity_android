package com.edity.app.make.cut

import com.edity.app.core.generated.AIJob
import com.edity.app.core.generated.AIJobList
import com.edity.app.core.generated.Clip
import com.edity.app.core.generated.MediaAsset
import com.edity.app.core.generated.Project
import com.edity.app.core.net.json
import java.nio.file.Files
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** A request to the AI that was cut short: what is written down, and how it is said to stand */
class HeldCutsTest {
    private val now = System.currentTimeMillis()
    private fun kept(vararg jobs: Pair<String, String>, since: Long = now) = AiRun.Kept("run_test", "prj", jobs.toMap(), since)
    private fun job(id: String, step: String, status: String) = AIJob(id = id, step = step, status = status)

    @Test fun whatIsWrittenDownComesBack() = runBlocking {
        val clip = MediaAsset(id = "ast_1", kind = "video", name = "รีวิว.mp4", duration = 12.0, hasAudio = true)
        // a clip at second 0: a value at its default must not get lost on the way
        val project = Project(id = "prj", name = "คลิป", clips = listOf(Clip(type = "video", id = "c1", trackId = "v", start = 0.0, duration = 2.0, assetId = "ast_1")), assets = listOf(clip))
        val asked = CutWork.Request("ตัดให้กระชับ", follows = false, brief = json("goal" to "x"), reply = CutReply(json("q" to 45), mapOf("q_look" to "ฟ้าอ่อน"), "โน้ต"))
        val work = CutWork.Kept(CutOrder(clips = listOf(clip), words = "ตัดให้กระชับ", tier = "balanced"), listOf(clip), false, project, asked, false, false, mapOf("ast_1@0" to json("a" to 1)), null, emptyList(), emptyMap())
        val dir = Files.createTempDirectory("held").toFile()
        try {
            val shelf = HeldCuts(dir)
            shelf.write(HeldCut(kept("refine" to "job_1"), work = work, change = "ซับใหญ่ขึ้น"), HeldCuts.STUDIO)
            shelf.write(HeldCut(kept("revise" to "job_2"), words = "ซับใหญ่ขึ้น", stopped = HeldState.Failed, why = "x", selection = listOf("c1"), time = 2.0), "prj")

            // the app was closed
            val next = HeldCuts(dir)
            assertEquals(mapOf(HeldCuts.STUDIO to HeldState.Going, "prj" to HeldState.Failed), next.states.toMap())
            val h = requireNotNull(next.open(HeldCuts.STUDIO))
            val k = requireNotNull(h.work)
            assertEquals("job_1", AiRun(h.run).job("refine"))
            assertEquals("ซับใหญ่ขึ้น", h.change)
            assertEquals(project, k.project)
            assertEquals(work.order, k.order)
            assertEquals(asked.brief, k.now.brief)
            assertEquals("ฟ้าอ่อน", k.now.reply?.custom?.get("q_look"))
            assertEquals(JsonPrimitive(45), k.now.reply?.answers?.get("q"))
            assertEquals(listOf("ast_1"), k.files.map { it.id })
            assertTrue(next.texts().any { "\"ast_1\"" in it })
            assertEquals(listOf("c1"), next.open("prj")?.selection)
            assertNull(next.open("other"))
        } finally {
            dir.deleteRecursively()
        }
        Unit
    }

    @Test fun howItStandsIsSaid() {
        val h = HeldCut(kept("upload:a" to "j0", "refine" to "j1", "review" to "j2"))
        assertEquals(HeldState.Going, h.state)
        assertEquals(HeldState.Going, h.state(AIJobList(listOf(job("j2", "review", "running"), job("j1", "refine", "done")))))
        assertEquals(HeldState.Ready, h.state(AIJobList(listOf(job("j2", "review", "done"), job("j1", "refine", "done")))))
        // the hand-off of the clip is gone, which costs nothing; a paid step that is gone ends it
        assertEquals(HeldState.Expired, h.state(AIJobList(listOf(job("j2", "review", "done")))))
        val old = kept("plan" to "j1", since = now - 8 * 86_400_000L)
        assertEquals(HeldState.Expired, HeldCut(old).state)
        assertEquals(HeldState.Ready, HeldCut(old, rendering = true).state)
        assertEquals(HeldState.Credits, HeldCut(kept("plan" to "j1"), stopped = HeldState.Credits).state)
        HeldState.entries.forEach { if (it == HeldState.Lost) assertNull(it.action) else assertNotNull(it.action) }
    }

    @Test fun aRunKnowsItsSteps() {
        val run = AiRun(kept())
        var written = 0
        run.changed = { written++ }
        assertFalse(run.begun)
        run.started("plan", "job_1")
        run.started("review") // ran inside one long call: begun, but no job to ask for
        assertTrue(run.begun)
        assertEquals("job_1", run.job("plan"))
        assertNull(run.job("review"))
        assertEquals(2, written)
    }
}
