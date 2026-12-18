package com.edity.app.editor.cloud

import com.edity.app.core.generated.Clip
import com.edity.app.core.generated.MediaAsset
import com.edity.app.core.generated.Project
import com.edity.app.core.net.json
import com.edity.app.editor.engine.ProjectJson
import com.edity.app.editor.engine.TimelineOps
import com.edity.app.editor.media.AccountProjects
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonPrimitive
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

/** The rules all three editors follow to keep projects in step with the account: docs/EDITOR_FORMAT.md 7.7 of the website */
class ProjectSyncTest {
    private val server = FakeAccount()
    private val phones = ArrayList<Phone>()

    /** one device with its own disk */
    private inner class Phone(name: String = "Android", guest: Boolean = false) {
        val root: File = Files.createTempDirectory("shelf").toFile()
        val main = Dispatchers.Default.limitedParallelism(1)
        val scope = CoroutineScope(SupervisorJob() + main)
        val line = server.Line(name)
        private val account = line.takeUnless { guest }
        var wifi = true
        var shelf = made()
        init { phones += this }

        private fun made() = AccountProjects("me", root, account, scope, { wifi }, {})
        /** the app was closed and opened again */
        fun restart() { shelf.sync.stop(); shelf = made() }
        suspend fun round() {
            withContext(main) { shelf.sync.go() }.join()
            settle()
        }
        /** what runs beside the rounds */
        suspend fun settle() { repeat(20) { withContext(main) {}; delay(2) } }
        suspend fun edit(id: String, change: (Project) -> Project) = shelf.write(change(shelf.read(id)!!))
        suspend fun name(id: String) = shelf.read(id)?.name
        fun of(id: String) = shelf.line(id)
        suspend fun delete(id: String) = withContext(main) { shelf.delete(id) }.also { settle() }
        fun open(id: String) = Room(this, id).also { shelf.rooms += it }
    }

    /** an editor with a project open */
    private class Room(private val phone: Phone, start: String) : OpenRoom {
        var project = runBlocking { phone.shelf.read(start)!! }
        var unsaved = false
        val said = ArrayList<String>()
        val got = ArrayList<String>()
        var replaced = 0
        override val id get() = project.id
        override var atWork = false
        override suspend fun writeDown(): Project = project.also { if (unsaved) { unsaved = false; phone.shelf.write(it) } }
        /** a finger between the disk and the screen */
        var finger: (() -> Unit)? = null
        override fun replace(by: Project, instead: Project): Boolean {
            finger?.let { finger = null; it() }
            return (project == instead).also { if (it) { project = by; replaced++ } }
        }
        override fun goOnAs(id: String, name: String) { project = project.copy(id = id, name = name); unsaved = true }
        override fun found(assetId: String) { got += assetId }
        override fun say(text: String) { said += text }
        fun edit(name: String) { project = project.copy(name = name); unsaved = true }
    }

    @After fun clean() = phones.forEach { it.scope.cancel(); it.root.deleteRecursively() }

    private fun asset(id: String) = MediaAsset(id = id, kind = "video", name = "$id.mp4", duration = 8.0, width = 1080.0, height = 1920.0, thumbnail = "data:small", hasAudio = true, source = "upload")
    private fun project(name: String, vararg files: String): Project {
        val p = TimelineOps.create(name, "9:16")
        return files.fold(p) { x, f -> TimelineOps.append(x, asset(f)) }
    }

    // ---- what is kept

    @Test fun timelineGoesUpByItselfAndComesDownOnAnotherDevice() = runBlocking {
        val (a, b) = Phone("iPhone") to Phone("Android")
        val id = a.shelf.write(project("รีวิว", "ast_1"))
        a.round()
        assertEquals(1, server.version(id))
        assertFalse(a.of(id)!!.dirty)
        assertEquals(1L, a.of(id)!!.base)
        assertNull(a.of(id)!!.saveId)
        // in the list of the other device before it is there, then brought by opening it
        b.round()
        assertEquals("ตัดล่าสุดบน iPhone", b.shelf.standingOf(id)!!.text)
        withContext(b.main) { b.shelf.sync.bring(id) }
        assertEquals("รีวิว", b.name(id))
        assertFalse(b.of(id)!!.dirty)
        // a second round has nothing to say to the account
        server.calls.clear()
        a.round(); b.round()
        assertEquals(listOf("list", "list"), server.calls)
    }

    @Test fun guestsStayOnThePhone() = runBlocking {
        val g = Phone(guest = true)
        val id = g.shelf.write(project("ของฉัน"))
        g.round()
        assertEquals(ProjectSync.State.Off, g.shelf.sync.state)
        assertEquals("อยู่ในเครื่องนี้", g.shelf.standingOf(id)!!.text)
        assertTrue(server.calls.isEmpty())
    }

    @Test fun theIdOfAFreshPageIsReplaced() = runBlocking {
        val a = Phone()
        a.shelf.write(project("จากเว็บ").copy(id = "prj_initial"))
        a.round()
        val id = server.kept.keys.single()
        assertTrue(id != "prj_initial" && id.startsWith("prj_"))
        assertEquals(listOf(id), a.shelf.lines.map { it.id })
    }

    // ---- what counts as a change

    @Test fun addressesAndSmallPicturesAreNoChange() = runBlocking {
        val a = Phone()
        val id = a.shelf.write(project("รีวิว", "ast_1"))
        a.round()
        val before = a.of(id)
        a.edit(id) { p -> p.copy(assets = p.assets.map { it.copy(url = "blob:here", thumbnail = "data:other") }) }
        assertEquals(before, a.of(id))
        // and the picture is kept all the same
        assertEquals("data:other", a.shelf.read(id)!!.assets.single().thumbnail)
        a.edit(id) { it.copy(name = "รีวิว 2") }
        assertTrue(a.of(id)!!.dirty)
        a.round()
        assertEquals(2, server.version(id))
    }

    @Test fun numbersAndNullsAreComparedByWhatTheyMean() {
        fun j(s: String) = com.edity.app.core.net.AppJson.parseToJsonElement(s)
        assertTrue(ProjectJson.same(j("""{"a":30,"b":null,"c":[1.0]}"""), j("""{"a":30.0,"c":[1]}""")))
        assertFalse(ProjectJson.same(j("""{"a":30}"""), j("""{"a":"30"}""")))
        assertFalse(ProjectJson.same(j("""{"a":[1,2]}"""), j("""{"a":[2,1]}""")))
        assertFalse(ProjectJson.same(j("""{"a":0}"""), j("""{}""")))
    }

    @Test fun whatThisAppDoesNotKnowTravelsAlong() = runBlocking {
        val (a, b) = Phone("iPhone") to Phone()
        val id = a.shelf.write(project("รีวิว", "ast_1"))
        a.round()
        // a newer website put something into it
        val k = server.kept.getValue(id)
        server.kept[id] = FakeAccount.Kept(k.project.copy(version = 2.0, saveId = "web", device = "เว็บบน Mac"), k.data.with("aurora" to 7), k.assets)
        b.round()
        withContext(b.main) { b.shelf.sync.bring(id) }
        b.edit(id) { it.copy(name = "รีวิวแก้แล้ว") }
        b.round()
        assertEquals(3, server.version(id))
        assertEquals(JsonPrimitive(7), server.kept.getValue(id).data["aurora"])
        // a clip at second 0 says so: the other editors read the number
        assertNotNull(server.kept.getValue(id).data.clips.first().let { it as kotlinx.serialization.json.JsonObject }["start"])
    }

    // ---- one round

    @Test fun theAccountsVersionTakesThePlaceOfOneNobodyTouched() = runBlocking {
        val (a, b) = Phone("iPhone") to Phone()
        val id = a.shelf.write(project("หนึ่ง", "ast_1"))
        a.round(); b.round()
        withContext(b.main) { b.shelf.sync.bring(id) }
        b.shelf.write(b.shelf.read(id)!!.let { p -> p.copy(assets = p.assets.map { it.copy(thumbnail = "data:mine") }) })
        val room = b.open(id)
        a.edit(id) { it.copy(name = "สอง") }
        a.round(); b.round()
        assertEquals("สอง", b.name(id))
        assertEquals(1, room.replaced)
        assertEquals("สอง", room.project.name)
        assertEquals(listOf("อัปเดตงานล่าสุดจาก iPhone แล้ว"), room.said)
        // the small picture of this phone stays
        assertEquals("data:mine", b.shelf.read(id)!!.assets.single().thumbnail)
        assertEquals(1, b.shelf.lines.size)
        assertFalse(b.of(id)!!.dirty)
    }

    @Test fun workOnBothSidesIsKeptAsACopy() = runBlocking {
        val (a, b) = Phone("iPhone") to Phone()
        val id = a.shelf.write(project("รีวิว"))
        a.round(); b.round()
        withContext(b.main) { b.shelf.sync.bring(id) }
        b.line.offline = true
        b.edit(id) { it.copy(name = "ของแอนดรอยด์") }
        b.round()
        assertEquals("อยู่ในเครื่องนี้ รอเชื่อมต่อ", b.shelf.standingOf(id)!!.text)
        a.edit(id) { it.copy(name = "ของไอโฟน") }
        a.round()
        b.line.offline = false
        b.round()
        assertEquals("ของไอโฟน", b.name(id))
        val copy = b.shelf.lines.single { it.id != id }
        assertEquals("ของแอนดรอยด์ (สำเนาจากเครื่องนี้)", copy.name)
        assertEquals("ของแอนดรอยด์ (สำเนาจากเครื่องนี้)", b.name(copy.id))
        assertEquals(copy.id, b.shelf.read(copy.id)!!.id)
        assertEquals(setOf("ของไอโฟน", "ของแอนดรอยด์ (สำเนาจากเครื่องนี้)"), server.names().toSet())
        assertFalse(b.of(id)!!.dirty || b.of(copy.id)!!.dirty)
        // a copy of a copy does not get the words twice
        assertEquals(1, Regex("สำเนา").findAll(copy.name).count())
    }

    @Test fun theOpenEditorGoesOnWithTheCopy() = runBlocking {
        val (a, b) = Phone("iPhone") to Phone()
        val id = a.shelf.write(project("รีวิว"))
        a.round(); b.round()
        withContext(b.main) { b.shelf.sync.bring(id) }
        val room = b.open(id)
        // only on screen so far
        room.edit("บนจอ")
        a.edit(id) { it.copy(name = "ของไอโฟน") }
        a.round(); b.round()
        assertEquals(0, room.replaced)
        assertEquals("บนจอ (สำเนาจากเครื่องนี้)", room.project.name)
        assertTrue(room.id != id)
        assertEquals(listOf("iPhone แก้โปรเจกต์นี้ไว้ก่อนแล้ว งานบนหน้าจอนี้จึงเก็บแยกเป็นสำเนา"), room.said)
        assertEquals("บนจอ (สำเนาจากเครื่องนี้)", b.name(room.id))
        assertEquals("ของไอโฟน", b.name(id))
        assertEquals(2, server.kept.size)
    }

    @Test fun aConflictThatShowsOnlyWhenSavingIsTheSame() = runBlocking {
        val (a, b) = Phone("iPhone") to Phone()
        val id = a.shelf.write(project("รีวิว"))
        a.round(); b.round()
        withContext(b.main) { b.shelf.sync.bring(id) }
        b.edit(id) { it.copy(name = "ของแอนดรอยด์") }
        // the other device saves between the list and the save
        b.line.meanwhile = { b.line.meanwhile = { a.edit(id) { it.copy(name = "ของไอโฟน") }; a.round() } }
        b.round()
        assertEquals(setOf("ของไอโฟน", "ของแอนดรอยด์ (สำเนาจากเครื่องนี้)"), server.names().toSet())
        assertEquals("ของไอโฟน", b.name(id))
    }

    @Test fun aLostAnswerIsNoConflict() = runBlocking {
        val a = Phone()
        val id = a.shelf.write(project("หนึ่ง"))
        a.line.loseAnswers = 1
        a.round()
        assertEquals(ProjectSync.State.Offline, a.shelf.sync.state)
        assertEquals(1, server.version(id))
        assertEquals(server.kept.getValue(id).project.saveId, a.of(id)!!.saveId)
        // also after the app was closed, and worked on since
        a.restart()
        a.edit(id) { it.copy(name = "สอง") }
        a.round()
        assertEquals(listOf("สอง"), server.names())
        assertEquals(1, a.shelf.lines.size)
        assertEquals(server.version(id)!!.toLong(), a.of(id)!!.base)
        assertFalse(a.of(id)!!.dirty)
    }

    @Test fun deletedElsewhereGoesHereTooWhenNobodyTouchedIt() = runBlocking {
        val (a, b) = Phone("iPhone") to Phone()
        val id = a.shelf.write(project("รีวิว", "ast_1"))
        a.round(); b.round()
        withContext(b.main) { b.shelf.sync.bring(id) }
        b.shelf.media.place("ast_1", "mp4").writeText("film")
        a.delete(id)
        assertTrue(server.kept.isEmpty())
        b.round()
        assertNull(b.of(id))
        assertNull(b.shelf.media.file("ast_1"))
    }

    @Test fun deletedElsewhereButWorkedOnHereIsANewProject() = runBlocking {
        val (a, b) = Phone("iPhone") to Phone()
        val id = a.shelf.write(project("รีวิว"))
        a.round(); b.round()
        withContext(b.main) { b.shelf.sync.bring(id) }
        b.edit(id) { it.copy(name = "ยังแก้อยู่") }
        a.delete(id)
        b.round()
        assertEquals(listOf("ยังแก้อยู่"), server.names())
        assertEquals(1, server.version(id))
    }

    @Test fun deletedElsewhereWhileOpenWaitsForTheNextChange() = runBlocking {
        val (a, b) = Phone("iPhone") to Phone()
        val id = a.shelf.write(project("รีวิว"))
        a.round(); b.round()
        withContext(b.main) { b.shelf.sync.bring(id) }
        val room = b.open(id)
        a.delete(id)
        b.round()
        assertEquals(0L, b.of(id)!!.base)
        assertTrue(server.kept.isEmpty())
        room.edit("แก้ต่อ")
        b.round()
        assertEquals(listOf("แก้ต่อ"), server.names())
    }

    @Test fun deletingWithoutALineIsHeardLater() = runBlocking {
        val a = Phone()
        val id = a.shelf.write(project("รีวิว"))
        a.round()
        a.line.offline = true
        a.delete(id)
        assertNull(a.of(id))
        assertEquals(1, server.kept.size)
        assertNull(a.shelf.items().find { it.id == id })
        a.restart()
        a.line.offline = false
        a.round()
        assertTrue(server.kept.isEmpty())
        assertTrue(a.shelf.gone().isEmpty())
        assertTrue(a.shelf.lines.isEmpty())
    }

    @Test fun deletedWhileItsSaveWasOnTheWay() = runBlocking {
        val a = Phone()
        val id = a.shelf.write(project("รีวิว"))
        a.line.meanwhile = { a.line.meanwhile = { a.shelf.delete(id) } }
        a.round()
        a.round()
        assertTrue(server.kept.isEmpty())
        assertTrue(a.shelf.lines.isEmpty())
    }

    @Test fun whatTheAccountHasNoRoomForStaysHere() = runBlocking {
        server.max = 1
        val a = Phone()
        val old = a.shelf.write(project("เก่า"))
        delay(3)
        val new = a.shelf.write(project("ใหม่"))
        a.round()
        // the one changed last goes first
        assertEquals(listOf("ใหม่"), server.names())
        assertEquals(Stay.Plan, a.of(old)!!.stay)
        assertEquals("อยู่ในเครื่องนี้ บัญชีเก็บครบ 1 โปรเจกต์แล้ว", a.shelf.standingOf(old)!!.text)
        // it is not asked again while there is no room
        server.calls.clear()
        a.edit(old) { it.copy(name = "เก่าแก้แล้ว") }
        a.round()
        assertEquals(listOf("list"), server.calls)
        a.delete(new)
        a.round()
        assertEquals(listOf("เก่าแก้แล้ว"), server.names())
        assertNull(a.of(old)!!.stay)
    }

    @Test fun aTimelineThatIsTooLargeStaysHereUntilItIsSmaller() = runBlocking {
        val a = Phone()
        val id = a.shelf.write(project("x").let { p -> p.copy(clips = listOf(Clip(type = "text", id = "c", text = "ก".repeat(1_300_000), duration = 1.0))) })
        a.round()
        assertEquals(Stay.Big, a.of(id)!!.stay)
        assertEquals("อยู่ในเครื่องนี้ โปรเจกต์ใหญ่เกินที่บัญชีเก็บได้", a.shelf.standingOf(id)!!.text)
        assertTrue(server.calls.none { it.startsWith("save") })
        a.edit(id) { it.copy(clips = emptyList()) }
        a.round()
        assertEquals(1, server.version(id))
    }

    @Test fun edityIsNotDisturbedAtWork() = runBlocking {
        val (a, b) = Phone("iPhone") to Phone()
        val id = a.shelf.write(project("รีวิว"))
        a.round(); b.round()
        withContext(b.main) { b.shelf.sync.bring(id) }
        val room = b.open(id).also { it.atWork = true }
        a.edit(id) { it.copy(name = "ของไอโฟน") }
        a.round(); b.round()
        assertEquals("รีวิว", room.project.name)
        room.edit("AI ตัดให้")
        b.round()
        assertEquals(id, room.id)
        // done: now the copy is made
        room.atWork = false
        b.round()
        assertEquals("AI ตัดให้ (สำเนาจากเครื่องนี้)", room.project.name)
        assertEquals("ของไอโฟน", b.name(id))
    }

    @Test fun whatWasDrawnWhileTheNewVersionCameIsNotLost() = runBlocking {
        val (a, b) = Phone("iPhone") to Phone()
        val id = a.shelf.write(project("รีวิว"))
        a.round(); b.round()
        withContext(b.main) { b.shelf.sync.bring(id) }
        val room = b.open(id)
        a.edit(id) { it.copy(name = "ของไอโฟน") }
        a.round()
        // between the list and the answer somebody changes something on screen
        b.line.meanwhile = { b.line.meanwhile = { room.edit("นิ้วไวกว่า") } }
        b.round(); b.round()
        assertEquals("นิ้วไวกว่า (สำเนาจากเครื่องนี้)", room.project.name)
        assertEquals(setOf("ของไอโฟน", "นิ้วไวกว่า (สำเนาจากเครื่องนี้)"), server.names().toSet())
    }

    @Test fun aChangeAfterTheNewVersionWasWrittenGoesOnAsACopy() = runBlocking {
        val (a, b) = Phone("iPhone") to Phone()
        val id = a.shelf.write(project("รีวิว"))
        a.round(); b.round()
        withContext(b.main) { b.shelf.sync.bring(id) }
        val room = b.open(id)
        room.finger = { room.edit("นิ้วไวกว่า") }
        a.edit(id) { it.copy(name = "ของไอโฟน") }
        a.round(); b.round()
        // nothing on screen moved, and neither of the two is lost
        assertEquals(0, room.replaced)
        assertTrue(room.id != id)
        assertEquals("ของไอโฟน", b.name(id))
        assertEquals(room.project.name, b.name(room.id))
        assertEquals(2, server.kept.size)
    }

    @Test fun oneRefusedProjectDoesNotHoldUpTheOthers() = runBlocking {
        val a = Phone()
        val fine = a.shelf.write(project("ดี"))
        delay(3)
        // the newest, so it comes first
        val odd = a.shelf.write(project("แปลก"))
        a.line.meanwhile = { a.line.meanwhile = { throw com.edity.app.core.net.ApiException(400, "รูปแบบโปรเจกต์ไม่ถูกต้อง") } }
        a.round()
        assertNotNull(server.kept[fine])
        assertNull(server.kept[odd])
        assertNotNull(a.of(odd))
    }

    @Test fun aRoundFollowsTheLastSaveByAFewSeconds() = runBlocking {
        val a = Phone()
        val id = a.shelf.write(project("รีวิว"))
        delay(1000)
        assertNull(server.kept[id])
        delay(3600)
        a.settle()
        assertNotNull(server.kept[id])
    }

    // ---- the list on this phone

    @Test fun aListFromBeforeIsKeptWithEverythingInIt() = runBlocking {
        val a = Phone()
        val p = project("ของเดิม", "ast_1")
        a.shelf.write(p)
        // as the app wrote it until now: no word of versions, and two files
        File(a.root, "projects/index.json").writeText("""[{"id":"${p.id}","name":"ของเดิม","changed":1700000000000,"seconds":8.0,"shape":"9:16","cover":0},{"id":"prj_lost","name":"หายไป"}]""")
        a.restart()
        val l = a.shelf.lines.single()
        assertEquals(listOf("ast_1"), l.files)
        assertTrue(l.dirty)
        a.round()
        assertEquals(1, server.version(p.id))
        // and without its index the list is read from the files
        File(a.root, "projects/index.json").delete()
        a.restart()
        assertEquals(listOf("ของเดิม"), a.shelf.lines.map { it.name })
    }

    // ---- files

    @Test fun filesGoUpOnlyWhenAskedForAndOnlyOverWifi() = runBlocking {
        val a = Phone()
        val id = a.shelf.write(project("รีวิว", "ast_1", "ast_2"))
        a.shelf.media.place("ast_1", "mp4").writeText("film one")
        a.shelf.media.place("ast_2", "mp4").writeText("film two")
        a.round()
        assertTrue(server.files.isEmpty())
        assertEquals("ซิงก์แล้ว", a.shelf.standingOf(id)!!.text)
        a.wifi = false
        withContext(a.main) { a.shelf.sync.keepFiles(id, true) }
        a.round()
        assertTrue(server.files.isEmpty())
        assertEquals("รอ Wi-Fi", a.shelf.standingOf(id)!!.text)
        a.wifi = true
        withContext(a.main) { a.shelf.sync.lineChanged(true) }
        a.round()
        assertEquals(setOf("ast_1", "ast_2"), server.files.keys)
        assertEquals("ซิงก์แล้ว", a.shelf.standingOf(id)!!.text)
        // off again: the account lets go of them
        withContext(a.main) { a.shelf.sync.keepFiles(id, false) }
        a.round()
        assertTrue(server.files.isEmpty())
    }

    @Test fun aFileThereIsNoRoomForStaysHere() = runBlocking {
        val a = Phone()
        server.room = ProjectAccount.Room(10, 1000)
        val id = a.shelf.write(project("รีวิว", "ast_1", "ast_2"))
        a.shelf.media.place("ast_1", "mp4").writeText("small")
        a.shelf.media.place("ast_2", "mp4").writeText("much too large for it")
        withContext(a.main) { a.shelf.sync.keepFiles(id, true) }
        a.round()
        assertEquals(setOf("ast_1"), server.files.keys)
        assertEquals(Stay.Storage, a.of(id)!!.stay)
        assertEquals("ซิงก์แล้ว แต่พื้นที่ไม่พอเก็บไฟล์", a.shelf.standingOf(id)!!.text)
        // room again: the next round goes on with it
        server.room = ProjectAccount.Room(1000, 1000)
        a.round()
        assertEquals(setOf("ast_1", "ast_2"), server.files.keys)
        assertNull(a.of(id)!!.stay)
    }

    @Test fun filesUsedFirstComeFirst() {
        val p = project("x", "ast_1", "ast_2").let { it.copy(clips = it.clips.map { c -> if (c.assetId == "ast_1") c.copy(start = 8.0) else c.copy(start = 0.0) }) }
        assertEquals(listOf("ast_2", "ast_1", "ast_9"), listOf("ast_1", "ast_9", "ast_2").sortedBy { firstUse(p, it) })
    }

    // ---- words

    @Test fun howAProjectStandsIsSaid() {
        val c = ShelfItem("p", "x", 0, 1.0, "9:16", null, kept = true, files = 2, keepFiles = true, filesKept = 2)
        fun say(c: ShelfItem, s: ProjectSync.State = ProjectSync.State.Done) = standing(c, s, max = 10).text
        assertEquals("กำลังอัปโหลดไฟล์ 40%", standing(c, ProjectSync.State.Done, ProjectFiles.Busy(true, 40)).text)
        assertEquals("กำลังโหลดไฟล์ 40%", standing(c, ProjectSync.State.Done, ProjectFiles.Busy(false, 40)).text)
        assertEquals("ไฟล์ยังไม่ครบ ขาด 2 ไฟล์", say(c.copy(gaps = 2)))
        assertEquals("ซิงก์แล้ว", say(c))
        assertEquals("ซิงก์แล้ว ไฟล์ยังขึ้นไม่ครบ", say(c.copy(filesKept = 1)))
        assertEquals("กำลังซิงก์", say(c.copy(dirty = true)))
        assertEquals("อยู่ในเครื่องนี้", say(c.copy(dirty = true, kept = false)))
        assertEquals("อยู่ในเครื่องนี้ รอเชื่อมต่อ", say(c.copy(dirty = true), ProjectSync.State.Offline))
        assertEquals("ตัดล่าสุดบน Mac", say(c.copy(here = false, device = "เว็บบน Mac")))
    }
}
