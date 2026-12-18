package com.edity.app.editor.cloud

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.edity.app.core.Online
import com.edity.app.core.generated.CloudProject
import com.edity.app.core.generated.Project
import com.edity.app.core.net.ApiException
import com.edity.app.core.store.Store
import com.edity.app.core.upload.UploadNote
import com.edity.app.editor.engine.asset
import com.edity.app.editor.media.AccountProjects
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** which line large files may take */
internal object FileLine {
    private var saved by Store.flag("sync.mobile", false)
    private var now by mutableStateOf<Boolean?>(null)
    /** the person lets files of projects use mobile data too */
    var overMobile: Boolean
        get() = now ?: saved
        set(on) { saved = on; now = on }
    val free get() = Online.now && (Online.free || overMobile)
}

/**
 * The person's own files between this phone and the account: up for the projects that keep them, down for the project that is opened.
 * One after the other, and only over Wi-Fi unless the person allows mobile data. A file that was cut short goes on where it stopped.
 */
@Stable
internal class ProjectFiles(
    private val shelf: AccountProjects, private val account: ProjectAccount?, private val scope: CoroutineScope,
    private val free: () -> Boolean, private val note: (CloudProject) -> Unit,
) {
    /** [up] to the account, otherwise to this phone */
    data class Busy(val up: Boolean, val pct: Int)

    /** by project */
    var busy by mutableStateOf(emptyMap<String, Busy>())
        private set
    /** projects whose files wait for Wi-Fi */
    var waiting by mutableStateOf(emptySet<String>())
        private set

    /** files this phone has not and the account has, as far as it was asked */
    var offered by mutableStateOf(emptySet<String>())
        private set

    private var up: Job? = null
    private var again = false
    private var down: Pair<String, Job>? = null

    private fun busy(id: String, up: Boolean, pct: Float?) {
        val to = pct?.let { Busy(up, (it * 100).toInt().coerceIn(0, 100)) }
        if (busy[id] == to) return
        busy = if (to == null) busy - id else busy + (id to to)
    }

    /** the files the account waits for, of every project that keeps them. After a round, because that is when both sides are known */
    fun sendAll() {
        if (account == null) return
        if (up?.isActive == true) { again = true; return }
        up = scope.launch {
            try {
                do {
                    again = false
                    for (l in shelf.lines) if (l.keepFiles && l.base > 0) try { send(account, l.id) } catch (e: ApiException) { if (!e.aboutThisOne) throw e }
                } while (again)
            } catch (_: ApiException) {
                // the next round goes on with it
            }
        }
    }

    private suspend fun send(account: ProjectAccount, id: String) {
        val c = shelf.sync.list.find { it.id == id } ?: return
        if (c.filesKept >= c.files) return
        val l = shelf.line(id) ?: return
        val p = shelf.read(id) ?: return
        val there = account.open(id, l.base).files.mapTo(HashSet()) { it.assetId }
        val wanted = l.files.orEmpty().filter { it !in there }.mapNotNull { a -> p.asset(a)?.let { x -> shelf.media.file(a)?.let { x to it } } }
        if (wanted.isEmpty()) return
        if (!free()) { waiting = waiting + id; return }
        waiting = waiting - id
        val room = account.room() ?: return
        var left = room.left
        var small = false
        val all = wanted.sumOf { it.second.length() }.coerceAtLeast(1).toFloat()
        var sent = 0L
        var going = true
        busy(id, true, 0f)
        try {
            for ((a, f) in wanted) {
                // switched off, or deleted, while the files before this one went up
                if (shelf.line(id)?.keepFiles != true) return
                val size = f.length()
                if (size > left || size > room.oneFile) { small = true; continue }
                val paper = UploadNote(shelf.uploadNote(a.id))
                try {
                    val url = account.upload(f, a, paper) { part -> scope.launch { if (going) busy(id, true, (sent + size * part) / all) } }
                    account.keep(a.id, url, a.name)
                } catch (e: ApiException) {
                    // offline: what was sent is still good next time. Otherwise the server has let go of it
                    if (e.aboutThisOne) paper.done()
                    if (e.code != "storage") throw e
                    small = true
                    continue
                }
                paper.done()
                sent += size
                left -= size
            }
            shelf.patch(id) { it.copy(stay = if (small) Stay.Storage else it.stay.takeIf { s -> s != Stay.Storage }) }
            note(account.open(id, l.base).project)
        } finally {
            going = false
            busy(id, true, null)
        }
    }

    /** Reads the files of a project that the account has and this phone does not, those used first on the timeline first. One project at a time: the one that was opened last */
    fun bring(id: String) {
        if (account == null) return
        down?.let { (was, job) -> if (job.isActive) { if (was == id) return; job.cancel() } }
        down = id to scope.launch {
            var going = true
            try {
                get(account, id) { part -> scope.launch { if (going) busy(id, false, part) } }
            } catch (e: ApiException) {
                if (e.status == 507) shelf.rooms.find { it.id == id }?.say(e.message)
            } finally {
                going = false
                if (busy[id]?.up == false) busy(id, false, null)
            }
            shelf.count()
        }
    }

    private suspend fun get(account: ProjectAccount, id: String, tell: (Float) -> Unit) {
        val p = shelf.read(id) ?: return
        val l = shelf.line(id)?.takeIf { it.base > 0 } ?: return
        val away = shelf.media.away(l.files.orEmpty())
        if (away.isEmpty()) { waiting = waiting - id; return }
        suspend fun kept() = account.open(id, l.base).files.filter { it.assetId in away }.sortedBy { f -> firstUse(p, f.assetId) }
        var files = kept()
        offered = offered - away + files.map { it.assetId }
        if (files.isEmpty()) return
        if (!free()) { waiting = waiting + id; return }
        waiting = waiting - id
        val all = files.sumOf { it.bytes }.coerceAtLeast(1.0)
        var got = 0.0
        for (i in files.indices) {
            val kind = p.asset(files[i].assetId)?.kind ?: "video"
            val before = got
            suspend fun one() = shelf.media.bring(files[i], kind) { n -> tell(((before + n) / all).toFloat()) }
            tell((got / all).toFloat())
            try {
                one()
            } catch (e: ApiException) {
                if (e.code != "link") throw e
                // the links are good for a day: ask for new ones, once
                val fresh = kept().associateBy { it.assetId }
                files = files.map { fresh[it.assetId] ?: it }
                one()
            }
            got += files[i].bytes
            shelf.rooms.toList().forEach { it.found(files[i].assetId) }
        }
    }

    /** Wi-Fi came or went, or the person changed what is allowed. With a line there is a round after this, which begins again what is missing */
    fun lineChanged(online: Boolean) {
        if (free()) { waiting = emptySet(); return }
        val stopped = busy.keys
        stop()
        if (online) waiting = waiting + stopped
    }

    fun stop(id: String) { if (down?.first == id) down?.second?.cancel() }
    fun stop() {
        up?.cancel()
        down?.second?.cancel()
        busy = emptyMap()
    }
}

/** where a file is first seen or heard, s; what is not on the timeline comes last */
internal fun firstUse(p: Project, asset: String): Double = p.clips.filter { it.assetId == asset }.minOfOrNull { it.start } ?: Double.MAX_VALUE
