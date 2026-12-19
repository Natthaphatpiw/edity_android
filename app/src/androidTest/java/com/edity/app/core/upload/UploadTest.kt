package com.edity.app.core.upload

import android.media.MediaMetadataRetriever
import androidx.test.platform.app.InstrumentationRegistry
import com.edity.app.core.Core
import com.edity.app.core.Hosts
import com.edity.app.core.media.Picked
import com.edity.app.core.net.ApiException
import com.edity.app.core.session.Session
import com.edity.app.shared.download
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.security.MessageDigest
import kotlin.random.Random

/**
 * Files to a store and back, against the local API and its stand-in for the store. It runs only when asked, with the session token of a test account:
 * `adb shell am instrument -w -e upload <token> -e class com.edity.app.core.upload.UploadTest com.edity.app.test/androidx.test.runner.AndroidJUnitRunner`
 */
class UploadTest {
    private val dir get() = File(Core.context.cacheDir, "upload-test").apply { mkdirs() }

    @Before fun signIn() {
        val token = InstrumentationRegistry.getArguments().getString("upload")
        assumeTrue(token != null)
        assertTrue(Hosts.api.startsWith("http://"))
        runBlocking(Dispatchers.Main) { Session.begin(token!!, null) }
    }

    private fun file(bytes: Int): File = File(dir, "${Random.nextLong()}.mp4").apply { outputStream().use { o -> repeat(bytes shr 20) { o.write(Random.nextBytes(1 shl 20)) } } }
    private fun sum(of: java.io.InputStream): ByteArray = MessageDigest.getInstance("SHA-256").let { d -> of.use { s -> val b = ByteArray(1 shl 16); while (true) { val n = s.read(b); if (n < 0) break; d.update(b, 0, n) } }; d.digest() }
    /** read back the way the app does it */
    private suspend fun back(url: String): ByteArray = download(url, File(dir, "back-${Random.nextLong()}.mp4")).let { f -> sum(f.inputStream()).also { f.delete() } }

    @Test fun aSmallFileGoesWhole() = runBlocking {
        val f = file(1 shl 20)
        var part = 0f
        val url = Uploads.send(Picked.of(f, "video/mp4").copy(name = "คลิปของฉัน one.mp4"), UploadFor.Video) { part = it }
        assertTrue(url, "/v1/files/" in url && url.endsWith(".mp4"))
        assertEquals(1f, part)
        assertArrayEquals(sum(f.inputStream()), back(url))
    }

    @Test fun aLongUploadGoesOnAfterTheAppWasClosed() = runBlocking {
        val f = file(70 shl 20)
        val paper = File(dir, "note.json")
        val most = CompletableDeferred<Unit>()
        // four parts of 8 MB go at once, so past 32 MB of the 70 at least one of them has arrived whole
        val first = launch(Dispatchers.IO) { Uploads.send(Picked.of(f), UploadFor.Video, UploadNote(paper)) { if (it > 0.6f) most.complete(Unit) } }
        most.await()
        first.cancelAndJoin()
        val noted = UploadNote(paper).read(f.length())!!
        assertTrue(noted.ticket.isNotEmpty())
        var begun = -1f
        val url = Uploads.send(Picked.of(f), UploadFor.Video, UploadNote(paper)) { if (begun < 0) begun = it }
        // it went on from where it was, with the same file in the store
        assertEquals(noted.url, url)
        assertTrue("$begun", begun > 0.1f)
        assertArrayEquals(sum(f.inputStream()), back(url))
        // the address is kept until whoever asked for it has used it
        assertEquals(url, Uploads.send(Picked.of(f), UploadFor.Video, UploadNote(paper)))
        UploadNote(paper).done()
    }

    @Test fun aNoteTheServerDoesNotKnowStartsAgain() = runBlocking {
        val f = file(17 shl 20)
        val paper = File(dir, "old.json")
        UploadNote(paper).write(SentSoFar(f.length(), System.currentTimeMillis(), "http://localhost/x", "old.ticket", 8 shl 20))
        assertArrayEquals(sum(f.inputStream()), back(Uploads.send(Picked.of(f), UploadFor.Video, UploadNote(paper))))
        UploadNote(paper).done()
    }

    @Test fun whatIsNotAllowedSaysWhy() = runBlocking {
        val f = file(1 shl 20)
        try { Uploads.send(Picked.of(f, "application/zip"), UploadFor.Image); fail() } catch (e: ApiException) { assertEquals(400, e.status) }
        try { Uploads.send(Picked.of(f), UploadFor.Project("somebody_else")); fail() } catch (e: ApiException) { assertEquals("account", e.code) }
    }

    /** the phone's own player opens the API's address, whether the API sends the file itself or points to the store */
    @Test fun aStoredClipPlaysFromItsAddress(): Unit = runBlocking {
        val clip = InstrumentationRegistry.getArguments().getString("clip")
        assumeTrue(clip != null)
        MediaMetadataRetriever().use { m ->
            m.setDataSource(Hosts.absolute(clip!!), emptyMap())
            val length = m.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)!!.toLong()
            assertTrue(length > 1000)
            // and brought onto the phone, it is the same clip
            val here = download(clip, File(dir, "clip.mp4"))
            m.setDataSource(here.path)
            assertEquals(length, m.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)!!.toLong())
            here.delete()
        }
    }
}
