package com.edity.app.editor.cloud

import com.edity.app.core.generated.MediaAsset
import com.edity.app.core.generated.ProjectFile
import com.edity.app.core.net.ApiException
import com.edity.app.core.upload.SentSoFar
import com.edity.app.core.upload.UploadNote
import com.edity.app.editor.media.AccountMedia
import com.edity.app.shared.download
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.File
import java.net.InetAddress
import java.net.ServerSocket
import java.nio.file.Files
import kotlin.concurrent.thread

/** Footage on its way between this phone and the account, and which file may fill a gap */
class ProjectFilesTest {
    private val dir = Files.createTempDirectory("media").toFile()
    private val film = ByteArray(20 * 1024 * 1024) { (it * 31 + it / 1000).toByte() }
    /** what was asked for: "0-8388607" */
    private val ranges = ArrayList<String>()
    /** cuts the line after so many bytes of an answer, once */
    private var cutAfter = -1
    /** goes silent after so many bytes of an answer, once, and keeps the line open */
    private var hushAfter = -1
    /** so many answers come at 80 KB a second, a little at a time */
    private var slowLines = 0
    private var status = 206
    private val server = ServerSocket(0, 20, InetAddress.getByName("127.0.0.1"))

    init {
        thread(isDaemon = true) {
            while (!server.isClosed) runCatching {
                val line = server.accept()
                thread(isDaemon = true) { runCatching { line.use { s ->
                    val head = s.getInputStream().bufferedReader(Charsets.ISO_8859_1)
                    val range = generateSequence { head.readLine()?.ifEmpty { null } }.toList().first { it.startsWith("Range:") }.substringAfter("bytes=")
                    ranges += range
                    val (from, last) = if (status == 206) range.split("-").map { minOf(it.toInt(), film.lastIndex) } else listOf(0, film.lastIndex)
                    val out = s.getOutputStream()
                    if (status >= 400) { out.write("HTTP/1.1 $status No\r\nContent-Length: 0\r\nConnection: close\r\n\r\n".toByteArray()); return@use }
                    out.write("HTTP/1.1 $status OK\r\nContent-Length: ${minOf(last, film.lastIndex) - from + 1}\r\nContent-Type: video/mp4\r\n${if (status == 206) "Content-Range: bytes $from-${minOf(last, film.lastIndex)}/${film.size}\r\n" else ""}Connection: close\r\n\r\n".toByteArray())
                    if (hushAfter in 0..(last - from)) {
                        val n = hushAfter.also { hushAfter = -1 }
                        out.write(film, from, n)
                        out.flush()
                        Thread.sleep(60_000)
                    }
                    if (slowLines > 0) {
                        slowLines--
                        for (at in from..last step 8192) { out.write(film, at, minOf(8192, last - at + 1)); out.flush(); Thread.sleep(100) }
                        return@use
                    }
                    val n = if (cutAfter in 0..(last - from)) cutAfter.also { cutAfter = -1 } else last - from + 1
                    out.write(film, from, n)
                    out.flush()
                } } }
            }
        }
    }

    @After fun clean() { server.close(); dir.deleteRecursively() }

    private fun media() = AccountMedia("me", dir) {}
    private val file get() = ProjectFile("ast_1", "รีวิว.mp4", "video/mp4", film.size.toDouble(), "http://127.0.0.1:${server.localPort}/film")
    private val half = "ast_1.cloud.part"

    @Test fun aFilmComesInPiecesOntoTheDisk() = runBlocking {
        val m = media()
        var told = 0L
        val f = m.bring(file, "video", { Long.MAX_VALUE }) { told = it }
        assertEquals(listOf("0-8388607", "8388608-16777215", "16777216-20971519"), ranges)
        assertArrayEquals(film, f.readBytes())
        assertEquals(film.size.toLong(), told)
        assertEquals("ast_1.mp4", f.name)
        assertEquals(f, m.file("ast_1"))
    }

    @Test fun aLostLineCostsOnlyWhatWasNotWritten() = runBlocking {
        cutAfter = 3_000_000
        val f = media().bring(file, "video", { Long.MAX_VALUE }) {}
        assertArrayEquals(film, f.readBytes())
        assertEquals("3000000-11388607", ranges[1])
    }

    @Test fun aLineThatGoesSilentIsLeftForANewOne() = runBlocking {
        hushAfter = 3_000_000
        val start = System.nanoTime()
        val f = media().bring(file, "video", { Long.MAX_VALUE }) {}
        val took = (System.nanoTime() - start) / 1e9
        assertEquals("3000000-11388607", ranges[1])
        assertArrayEquals(film, f.readBytes())
        assertTrue("$took s", took < 12)
    }

    @Test fun aLineThatStaysSlowIsLeftForANewOne() = runBlocking {
        slowLines = 1
        val start = System.nanoTime()
        val f = media().bring(file, "video", { Long.MAX_VALUE }) {}
        val took = (System.nanoTime() - start) / 1e9
        assertArrayEquals(film, f.readBytes())
        // what the slow one brought stays, and the rest is not asked of it
        assertTrue(ranges[1], ranges[1].substringBefore('-').toInt() in 300_000..600_000)
        assertTrue("$took s", took < 12)
    }

    @Test fun itGoesOnAfterTheAppWasClosed() = runBlocking {
        File(dir, half).writeBytes(film.copyOf(10_000_000))
        val m = media()
        // a film that is half there is not there yet
        assertNull(m.file("ast_1"))
        assertEquals(setOf("ast_1"), m.away(listOf("ast_1")))
        assertArrayEquals(film, m.bring(file, "video", { Long.MAX_VALUE }) {}.readBytes())
        assertEquals("10000000-18388607", ranges.first())
        assertTrue(m.away(listOf("ast_1")).isEmpty())
        assertFalse(File(dir, half).exists())
    }

    @Test fun aServerThatSendsAllOfItIsFineToo() = runBlocking {
        status = 200
        File(dir, half).writeBytes(ByteArray(5_000))
        assertArrayEquals(film, media().bring(file, "video", { Long.MAX_VALUE }) {}.readBytes())
        assertEquals(1, ranges.size)
    }

    @Test fun aFileNobodyMeasuredComesTheSameWay() = runBlocking {
        cutAfter = 3_000_000
        val told = ArrayList<Float>()
        val f = download(file.url, File(dir, "clip.mp4")) { told += it }
        assertArrayEquals(film, f.readBytes())
        assertEquals(listOf("0-8388607", "3000000-11388607", "11388608-19777215", "19777216-20971519"), ranges)
        assertEquals(1f, told.last())
        assertFalse(File(dir, "clip.mp4.part").exists())
        // and as the film of an asset that has only an address
        val m = media()
        assertTrue(m.fetch(MediaAsset(id = "web_1", kind = "video", url = file.url + ".mp4")) {})
        assertArrayEquals(film, m.file("web_1")!!.readBytes())
        assertEquals("web_1.mp4", m.file("web_1")!!.name)
    }

    @Test fun aClipThatIsGoneIsNotAskedForAgain() = runBlocking {
        status = 404
        try {
            download(file.url, File(dir, "clip.mp4"))
            fail()
        } catch (e: ApiException) {
            assertEquals(404, e.status)
        }
        assertEquals(1, ranges.size)
        assertFalse(media().fetch(MediaAsset(id = "web_2", kind = "video", url = file.url + ".mp4")) {})
    }

    @Test fun anOldLinkIsToldApartAndWhatIsThereStays() = runBlocking {
        status = 403
        File(dir, half).writeBytes(film.copyOf(10_000_000))
        try {
            media().bring(file, "video", { Long.MAX_VALUE }) {}
            fail()
        } catch (e: ApiException) {
            assertEquals("link", e.code)
        }
        assertEquals(10_000_000L, File(dir, half).length())
    }

    @Test fun aFullPhoneSaysSoBeforeItBegins() = runBlocking {
        try {
            media().bring(file, "video", { 30_000_000 }) {}
            fail()
        } catch (e: ApiException) {
            assertEquals(507, e.status)
        }
        assertTrue(ranges.isEmpty())
    }

    @Test fun anUploadIsWrittenDownUntilTheAddressIsUsed() {
        val paper = File(dir, "uploads/ast_1.json")
        UploadNote(paper).write(SentSoFar(100, System.currentTimeMillis(), "https://api/v1/files/a.mp4", "ticket", 8_388_608))
        val back = UploadNote(paper).read(100)!!
        assertEquals("ticket", back.ticket)
        assertEquals("https://api/v1/files/a.mp4", back.url)
        // another file under this name, or one the store has let go of, begins anew
        assertNull(UploadNote(paper).read(101))
        UploadNote(paper).write(back.copy(since = System.currentTimeMillis() - 13 * 3_600_000L))
        assertNull(UploadNote(paper).read(100))
        UploadNote(paper).done()
        assertFalse(paper.exists())
    }

    @Test fun onlyTheSameFileFillsAGap() {
        val film = MediaAsset(id = "a", kind = "video", duration = 12.0, width = 1080.0, height = 1920.0)
        assertTrue(sameFile(film, film.copy(id = "b", duration = 12.4)))
        assertFalse(sameFile(film, film.copy(duration = 12.6)))
        assertFalse(sameFile(film, film.copy(kind = "audio")))
        val picture = MediaAsset(id = "p", kind = "image", width = 720.0, height = 1280.0)
        assertTrue(sameFile(picture, picture.copy(name = "other name")))
        assertFalse(sameFile(picture, picture.copy(width = 1280.0, height = 720.0)))
        // a project from before sizes were written down
        assertTrue(sameFile(picture.copy(width = null, height = null), picture))
        assertEquals("ยาว 12 วินาที", whatWasUsed(film))
        assertEquals("720 x 1280 พิกเซล", whatWasUsed(picture))
        assertNotNull(film)
    }
}
