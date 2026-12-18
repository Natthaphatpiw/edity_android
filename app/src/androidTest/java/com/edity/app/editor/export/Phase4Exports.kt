package com.edity.app.editor.export

import android.os.Debug
import androidx.test.platform.app.InstrumentationRegistry
import com.edity.app.core.generated.Project
import com.edity.app.core.net.ApiException
import com.edity.app.core.net.AppJson
import com.edity.app.editor.ExportOptions
import com.edity.app.editor.media.MediaShelf
import com.edity.app.editor.media.ProjectShelf
import kotlinx.coroutines.async
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import kotlin.math.abs
import kotlin.math.min

/**
 * Phase 4 of the phone plan: exports the shared test projects (made with the website's own timeline operations) so one
 * checker can read every frame code and every beep of the web, iPhone and Android files. Runs only when the folder
 * files/p4 of the app holds projects/ and media/ (adb push to /data/local/tmp, then run-as cp); writes exports/ and run.json there.
 * Pick cases with -e p4cases e01,e02.
 */
class Phase4Exports {
    @Serializable private class Size(val w: Int, val h: Int, val fps: Int)
    @Serializable private class Spec(val project: Project, val exports: List<Size>)

    private val runner = InstrumentationRegistry.getInstrumentation()
    private val dir get() = File(runner.targetContext.filesDir, "p4")
    private val only get() = InstrumentationRegistry.getArguments().getString("p4cases")?.split(",")?.toSet()
    private val json = AppJson

    private fun spec(name: String) = json.decodeFromString(Spec.serializer(), File(dir, "projects/$name.json").readText())

    private fun place(p: Project): List<File> = p.assets.map { a ->
        val target = MediaShelf.place(a.id, a.name.substringAfterLast('.'))
        File(dir, "media/${a.name}").copyTo(target, overwrite = true)
        target
    }

    private fun peakMb(): Int {
        val m = Debug.MemoryInfo()
        Debug.getMemoryInfo(m)
        return m.totalPss / 1024
    }

    @Test fun exportEveryCase() = runBlocking {
        assumeTrue(File(dir, "projects").isDirectory)
        val out = File(dir, "exports").apply { mkdirs() }
        val log = mutableMapOf<String, JsonObject>()
        val names = File(dir, "projects").list().orEmpty().filter { it.startsWith("e0") && it.endsWith(".json") }.map { it.removeSuffix(".json") }.sorted()
        for (name in names) {
            if (only != null && name !in only!!) continue
            val s = spec(name)
            val placed = place(s.project)
            try {
                for (e in s.exports) {
                    val key = "$name-${e.w}x${e.h}-${e.fps}"
                    val before = peakMb()
                    var peak = before
                    val watch = async { while (true) { peak = maxOf(peak, peakMb()); delay(200) } }
                    val start = System.nanoTime()
                    try {
                        val file = VideoExport.run(s.project, ExportOptions(height = min(e.w, e.h), fps = e.fps)) {}
                        val ms = (System.nanoTime() - start) / 1_000_000
                        file.copyTo(File(out, "$key.mp4"), overwrite = true)
                        file.delete()
                        log[key] = JsonObject(mapOf("ms" to JsonPrimitive(ms), "memory_mb" to JsonPrimitive(peak - before)))
                    } catch (x: ApiException) {
                        log[key] = JsonObject(mapOf("error" to JsonPrimitive(x.message)))
                    } finally {
                        watch.cancel()
                    }
                }
            } finally {
                placed.forEach { it.delete() }
            }
        }
        File(dir, "run.json").writeText(JsonObject(log).toString())
        assertTrue(log.values.none { "error" in it })
    }

    /** E06: a saved project opens again unchanged; a cancelled export leaves no file and the next one works; missing footage is refused */
    @Test fun recovery() = runBlocking {
        assumeTrue(File(dir, "projects").isDirectory)
        val s = spec("e02")
        val placed = place(s.project)
        val notes = mutableMapOf<String, String>()
        try {
            val shelf = ProjectShelf.current
            val draft = s.project.copy(id = "p4_reopen_${System.currentTimeMillis()}")
            shelf.write(draft)
            val back = shelf.read(draft.id)
            notes["reopen"] = if (back == draft) "same project after saving and opening" else "changed"
            assertEquals(draft, back)
            shelf.delete(draft.id)
            notes["delete"] = if (placed.all { !it.exists() }) "draft and its own footage removed" else "footage kept"
            place(s.project)

            val exports = File(runner.targetContext.cacheDir, "exports")
            val before = exports.list().orEmpty().toSet()
            val job = async { VideoExport.run(s.project, ExportOptions(height = 360, fps = 30)) {} }
            delay(400)
            job.cancel()
            notes["cancel"] = try { job.await().delete(); "finished before the cancel arrived" } catch (e: CancellationException) { "stopped: cancelled" }
            val left = exports.list().orEmpty().toSet() - before
            notes["left_behind"] = if (left.isEmpty()) "nothing" else left.joinToString(",")
            assertTrue("a cancelled export left $left", left.isEmpty())

            val again = VideoExport.run(s.project, ExportOptions(height = 360, fps = 30)) {}
            val r = android.media.MediaMetadataRetriever()
            val ms = try { r.setDataSource(again.path); r.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)!!.toLong() } finally { r.release() }
            again.delete()
            notes["retry"] = "ok, $ms ms"
            assertTrue(abs(ms - 11_000) < 50)

            placed.forEach { it.delete() }
            notes["missing"] = try {
                VideoExport.run(s.project, ExportOptions(height = 360, fps = 30)) {}.delete()
                "exported (wrong)"
            } catch (e: ApiException) { "refused: ${e.message}" }
            assertTrue(notes["missing"]!!.startsWith("refused"))
        } finally {
            placed.forEach { it.delete() }
            File(dir, "recovery.json").writeText(JsonObject(notes.mapValues { JsonPrimitive(it.value) }).toString())
        }
    }
}
