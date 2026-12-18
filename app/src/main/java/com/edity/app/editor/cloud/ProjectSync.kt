package com.edity.app.editor.cloud

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.edity.app.core.generated.CloudProject
import com.edity.app.core.net.ApiException
import com.edity.app.core.net.AppJson
import com.edity.app.core.net.json
import com.edity.app.editor.engine.TimelineOps
import com.edity.app.editor.media.AccountProjects
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * Keeps the projects of this phone in step with the account. Timelines go up by themselves; footage only for a project whose files
 * are kept, see [ProjectFiles]. The web and both apps follow the same rules (EDITOR_FORMAT 7.7): the newer version takes the place of
 * one nobody touched, and work that was made on an older version is kept beside it as a copy. Two timelines are never merged.
 *
 * A guest has no [account]: then this does nothing. Everything runs in [scope], on one thread.
 */
@Stable
internal class ProjectSync(private val shelf: AccountProjects, private val account: ProjectAccount?, private val scope: CoroutineScope, freeLine: () -> Boolean, private val say: (String) -> Unit) {
    enum class State { Off, Going, Done, Offline }

    var state by mutableStateOf(if (account == null) State.Off else State.Done)
        private set
    /** the account's projects, as it last said */
    var list by mutableStateOf(emptyList<CloudProject>())
        private set
    /** how many the plan keeps; 0 until the account has answered */
    var max by mutableIntStateOf(0)
        private set
    val files = ProjectFiles(shelf, account, scope, freeLine, ::note)

    private var round: Job? = null
    private var again = false
    private var timer: Job? = null

    init { shelf.onWork = { soon() } }

    // ---- when

    /** One round over every project. Asked for while one runs, it runs once more. The job ends with the last of them */
    fun go(): Job {
        timer?.cancel()
        timer = null
        round?.takeIf { it.isActive }?.let { again = true; return it }
        val job = scope.launch {
            if (account == null) return@launch shelf.count()
            state = State.Going
            try {
                do {
                    again = false
                    everything(account)
                } while (again)
                state = State.Done
                files.sendAll()
                shelf.rooms.lastOrNull()?.let { files.bring(it.id) }
            } catch (_: ApiException) {
                // no line, a server that is busy, or somebody else signed in: everything is safe here, and the next round tries again
                state = State.Offline
            } finally {
                round = null
                shelf.count()
            }
        }
        round = job
        return job
    }

    /** a few seconds after the last change */
    fun soon() {
        if (account == null) return
        scope.launch {
            timer?.cancel()
            timer = scope.launch { delay(SOON); timer = null; go() }
        }
    }

    /** the app goes to the back: what waits for its few seconds is sent now */
    fun leaving() { if (timer != null) go() }

    /** another line, or none */
    fun lineChanged(online: Boolean) {
        files.lineChanged(online)
        if (online) go()
    }

    fun stop() {
        timer?.cancel()
        round?.cancel()
        files.stop()
        shelf.onWork = {}
    }

    // ---- a round

    private fun room(id: String) = shelf.rooms.find { it.id == id }
    private fun note(p: CloudProject) { list = listOf(p) + list.filter { it.id != p.id } }

    private suspend fun everything(account: ProjectAccount) {
        for (g in shelf.gone()) each { letGo(account, g) }
        val all = account.all()
        // one that is deleted while this was on its way does not come back for a moment
        val going = shelf.gone().map { it.id }.toSet()
        list = all.items.filter { it.id !in going }
        max = all.max.toInt()
        shelf.rooms.toList().forEach { it.writeDown() }
        for (l in shelf.lines) if (l.id == "prj_initial") rename(l)
        for (id in shelf.lines.map { it.id }) each { one(account, id) }
    }

    /** The account refuses a project for a reason of its own: the others are none the worse for it */
    private inline fun each(one: () -> Unit) {
        try { one() } catch (e: ApiException) { if (!e.aboutThisOne) throw e }
    }

    /** Deleted here, so in the account too. Files only go from this phone after its answer, and never the footage of clips in the library */
    private suspend fun letGo(account: ProjectAccount, g: Goodbye, mine: Boolean = true) {
        var version = g.version
        while (true) try {
            val inClips = account.delete(g.id, version)
            shelf.dropUnused(g.files - inClips, after = g)
            return shelf.heard(g.id)
        } catch (e: ApiException) {
            if (e.code != "conflict") throw e
            val newer = e.newer
            // the answer to our own save got lost: there is nothing in it that was not known here
            if (g.saveId != null && newer.saveId == g.saveId && newer.version.toLong() != version) version = newer.version.toLong()
            else {
                shelf.heard(g.id)
                note(newer)
                return if (mine) say("อีกเครื่องหนึ่งทำงานต่อในโปรเจกต์นี้แล้ว จึงยังไม่ลบ") else Unit
            }
        }
    }

    private suspend fun one(account: ProjectAccount, id: String) {
        val l = shelf.line(id) ?: return
        val c = list.find { it.id == id }
        val version = c?.version?.toLong()
        if (version != null && version != l.base) {
            when {
                // the answer to our own save got lost: only the number is new
                l.saveId != null && c.saveId == l.saveId -> shelf.patch(id) { it.copy(base = version) }
                // น้อง Edity needs it as it is. The next round looks again
                room(id)?.atWork == true -> return
                l.dirty -> return split(account, l, c)
                else -> return pull(account, id)
            }
        } else if (version == null && l.base > 0 && isGone(account, l)) {
            val now = shelf.line(id) ?: return
            if (!now.dirty && room(id) == null) return letGo(account, shelf.part(id, Goodbye(id, now.base)), mine = false)
            // it was deleted on another device, but somebody works on it here: with the next change it is a new project
            shelf.patch(id) { it.copy(base = 0, synced = if (it.dirty) null else it.synced) }
        }
        val now = shelf.line(id) ?: return
        val full = now.stay == Stay.Plan && list.size >= max
        if (now.dirty && !full && now.stay != Stay.Big) push(account, id)
    }

    /** asked by name before anything is taken away: a list can be a moment old */
    private suspend fun isGone(account: ProjectAccount, l: ProjectLine): Boolean = try {
        account.open(l.id, l.base)
        false
    } catch (e: ApiException) {
        if (e.code == "deleted") true else throw e
    }

    /** Sends what changed. The caller knows the account has no newer version, or it turns out here */
    private suspend fun push(account: ProjectAccount, id: String) {
        while (true) {
            // what is remembered first, then the work: a change in between is sent twice rather than not at all
            val l = shelf.line(id) ?: return
            val data = shelf.work(id) ?: return
            val thumb = if (l.shown == 0L || l.cover > l.shown) shelf.thumb(id) else null
            val saveId = UUID.randomUUID().toString()
            val body = json("baseVersion" to l.base, "data" to data, "device" to account.device, "thumb" to thumb, "keepFiles" to l.keepFiles, "saveId" to saveId)
            if (bytes(body.toString()) > MOST) return shelf.patch(id) { it.copy(stay = Stay.Big) }
            shelf.patch(id) { it.copy(saveId = saveId) }
            try {
                val saved = account.save(id, body).project
                if (shelf.line(id) == null) {
                    // deleted here while it was on its way: this is the version to delete
                    shelf.stillGone(id, saved.version.toLong())
                    again = true
                    return
                }
                shelf.patch(id) {
                    it.copy(
                        base = saved.version.toLong(), synced = l.changed, saveId = null, keepFiles = if (it.changed == l.changed) saved.keepFiles else it.keepFiles,
                        stay = it.stay.takeIf { s -> s == Stay.Storage }, shown = if (thumb != null) l.cover.coerceAtLeast(1) else it.shown,
                    )
                }
                return note(saved)
            } catch (e: ApiException) {
                when {
                    e.code == "conflict" -> {
                        val newer = e.newer
                        if (l.saveId != null && newer.saveId == l.saveId) shelf.patch(id) { it.copy(base = newer.version.toLong()) }
                        else {
                            note(newer)
                            return if (room(id)?.atWork == true) Unit else split(account, l, newer)
                        }
                    }
                    // deleted on another device, worked on here since: it is a new project again
                    e.code == "deleted" && l.base > 0 -> shelf.patch(id) { it.copy(base = 0) }
                    e.code == "plan" -> return shelf.patch(id) { it.copy(stay = Stay.Plan, saveId = null) }
                    // no room for a file; any other time it is the timeline that is too large
                    e.code == "storage" -> return shelf.patch(id) { it.copy(stay = Stay.Storage, saveId = null) }
                    e.status == 413 -> return shelf.patch(id) { it.copy(stay = Stay.Big, saveId = null) }
                    else -> throw e
                }
            }
        }
    }

    /** takes the account's version, when nobody works on the one here */
    private suspend fun pull(account: ProjectAccount, id: String) {
        val seen = shelf.line(id)?.changed
        val d = account.open(id)
        val data = d.data ?: return
        // what is on screen may be newer than what was saved
        val before = room(id)?.writeDown()
        if (room(id)?.atWork == true || !shelf.takeIn(data, d.project, seen)) return
        note(d.project)
        val open = room(id) ?: return
        val p = shelf.read(id) ?: return
        if (open.replace(p, before ?: open.writeDown())) return open.say("อัปเดตงานล่าสุดจาก${d.project.device.ifEmpty { null }?.let { " $it " } ?: "อีกเครื่อง"}แล้ว")
        // a finger was quicker than the disk: what it made goes on beside the version that just came
        val name = copyName((before ?: p).name)
        open.goOnAs(TimelineOps.id("prj"), name)
        open.writeDown()
        open.say(apart(d.project))
        again = true
    }

    /** both were worked on: the account's keeps its name, the one here goes on as a copy */
    private suspend fun split(account: ProjectAccount, l: ProjectLine, newer: CloudProject) {
        val to = TimelineOps.id("prj")
        val name = copyName(l.name)
        val open = room(l.id)
        open?.goOnAs(to, name)
        shelf.splitOff(l.id, to, name)
        open?.writeDown()
        open?.say(apart(newer))
        pull(account, l.id)
        push(account, to)
    }

    /** the id of a fresh page on the web is the same everywhere, so it cannot be the name of one project */
    private suspend fun rename(l: ProjectLine) {
        val to = TimelineOps.id("prj")
        val open = room(l.id)
        open?.goOnAs(to, l.name)
        shelf.splitOff(l.id, to, l.name)
        open?.writeDown()
    }

    private fun apart(newer: CloudProject) = "${newer.device.ifEmpty { "อีกเครื่อง" }} แก้โปรเจกต์นี้ไว้ก่อนแล้ว งานบนหน้าจอนี้จึงเก็บแยกเป็นสำเนา"

    // ---- what the person does

    /** brings a project here that is only in the account */
    suspend fun bring(id: String) { pull(account ?: return, id) }

    /** from this phone and from the account, so from every other device too. Without a line the account hears about it later */
    suspend fun delete(id: String) {
        files.stop(id)
        if (account == null) return shelf.forget(id)
        val l = shelf.line(id)
        // one the account never had is told too: only it knows what the video library needs of it
        shelf.part(id, Goodbye(id, l?.base ?: list.find { it.id == id }?.version?.toLong() ?: 0, l?.saveId))
        list = list.filter { it.id != id }
        go()
    }

    suspend fun keepFiles(id: String, on: Boolean) {
        shelf.patch(id) { it.copy(keepFiles = on, changed = maxOf(System.currentTimeMillis(), it.changed + 1), stay = it.stay.takeIf { s -> s != Stay.Storage }) }
        go()
    }

    private companion object {
        const val SOON = 4000L
        const val MOST = 3_500_000
        fun bytes(s: String) = if (s.length > MOST) s.length else s.toByteArray().size
    }
}

private const val COPY = " (สำเนาจากเครื่องนี้)"
private const val SAVED = " (รุ่นที่บันทึกไว้)"

/** the name of this phone's work beside a newer version of the same project */
internal fun copyName(of: String) = of.replace(COPY, "").take(90) + COPY
/** the name of a project as a clip, an order or the AI kept it, beside what became of it since */
internal fun savedName(of: String) = of.replace(SAVED, "").take(90) + SAVED

/** about one project only, so a round goes on after it: no lost line, no busy server, no other account */
internal val ApiException.aboutThisOne get() = status in 400..499 && !needsSignIn && status != 408 && status != 429 && code != "account"
private val ApiException.newer get() = AppJson.decodeFromJsonElement(CloudProject.serializer(), answer?.get("project") ?: throw this)
