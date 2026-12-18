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
internal class ProjectSync(private val shelf: AccountProjects, private val account: ProjectAccount?, private val scope: CoroutineScope, freeLine: () -> Boolean) {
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
                // no line, or a server that is busy: everything is safe here, and the next round tries again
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
        for (id in shelf.gone()) {
            account.delete(id)
            shelf.heard(id)
        }
        val all = account.all()
        list = all.items
        max = all.max.toInt()
        shelf.rooms.toList().forEach { it.writeDown() }
        for (l in shelf.lines) if (l.id == "prj_initial") rename(l)
        for (id in shelf.lines.map { it.id }) try {
            one(account, id)
        } catch (e: ApiException) {
            // the server will not have this one as it is. The others are none the worse for it
            if (e.status !in 400..499 || e.needsSignIn || e.status == 408 || e.status == 429) throw e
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
            if (!now.dirty && room(id) == null) return shelf.forget(id)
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
                    // deleted here while it was on its way
                    shelf.addGone(id)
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
                        val newer = AppJson.decodeFromJsonElement(CloudProject.serializer(), e.answer?.get("project") ?: throw e)
                        if (l.saveId != null && newer.saveId == l.saveId) shelf.patch(id) { it.copy(base = newer.version.toLong()) }
                        else {
                            note(newer)
                            return if (room(id)?.atWork == true) Unit else split(account, l, newer)
                        }
                    }
                    // deleted on another device, worked on here since: it is a new project again
                    e.code == "deleted" && l.base > 0 -> shelf.patch(id) { it.copy(base = 0) }
                    e.code == "plan" -> return shelf.patch(id) { it.copy(stay = Stay.Plan, saveId = null) }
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

    private fun copyName(of: String) = of.replace(TAIL, "").take(90) + TAIL
    private fun apart(newer: CloudProject) = "${newer.device.ifEmpty { "อีกเครื่อง" }} แก้โปรเจกต์นี้ไว้ก่อนแล้ว งานบนหน้าจอนี้จึงเก็บแยกเป็นสำเนา"

    // ---- what the person does

    /** brings a project here that is only in the account */
    suspend fun bring(id: String) { pull(account ?: return, id) }

    /** from this phone and from the account, so from every other device too. Without a line the account hears about it later */
    suspend fun delete(id: String) {
        val l = shelf.line(id)
        val kept = account != null && (list.any { it.id == id } || l != null && (l.base > 0 || l.saveId != null))
        if (kept) shelf.addGone(id)
        files.stop(id)
        list = list.filter { it.id != id }
        shelf.forget(id)
        if (kept) go()
    }

    suspend fun keepFiles(id: String, on: Boolean) {
        shelf.patch(id) { it.copy(keepFiles = on, changed = maxOf(System.currentTimeMillis(), it.changed + 1), stay = it.stay.takeIf { s -> s != Stay.Storage }) }
        go()
    }

    private companion object {
        const val SOON = 4000L
        const val MOST = 3_500_000
        const val TAIL = " (สำเนาจากเครื่องนี้)"
        fun bytes(s: String) = if (s.length > MOST) s.length else s.toByteArray().size
    }
}
