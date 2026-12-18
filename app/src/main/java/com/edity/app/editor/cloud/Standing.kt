package com.edity.app.editor.cloud

import com.edity.app.core.generated.AspectRatio
import com.edity.app.core.generated.CloudProject
import com.edity.app.editor.media.AccountProjects
import java.time.Instant

/** One project of the list: on this phone, in the account, or both */
internal data class ShelfItem(
    val id: String, val name: String, val changed: Long, val seconds: Double, val shape: AspectRatio,
    /** an address for `NetImage` */
    val cover: String?,
    /** on this phone; otherwise only in the account */
    val here: Boolean = true,
    /** the account has it, in one version or another */
    val kept: Boolean = false,
    val dirty: Boolean = false,
    /** the person's own files: how many it uses, how many of them are not on this phone, how many the account has */
    val files: Int = 0, val gaps: Int = 0, val filesKept: Int = 0,
    val keepFiles: Boolean = false, val stay: Stay? = null,
    /** where it was saved last */
    val device: String = "",
)

/** where a project is kept and how far that has come, in a few words */
internal data class Standing(val text: String, val bad: Boolean = false)

/** The words of EDITOR_FORMAT 7.7, the same in all three editors */
internal fun standing(c: ShelfItem, state: ProjectSync.State, busy: ProjectFiles.Busy? = null, waiting: Boolean = false, max: Int = 0): Standing = when {
    busy != null -> Standing(if (busy.up) "กำลังอัปโหลดไฟล์ ${busy.pct}%" else "กำลังโหลดไฟล์ ${busy.pct}%")
    waiting -> Standing("รอ Wi-Fi")
    c.here && c.gaps > 0 -> Standing("ไฟล์ยังไม่ครบ ขาด ${c.gaps} ไฟล์", bad = true)
    state == ProjectSync.State.Off -> Standing("อยู่ในเครื่องนี้")
    !c.here -> Standing(if (c.device.isEmpty()) "อยู่ในบัญชี" else "ตัดล่าสุดบน ${c.device.replace("เว็บบน ", "")}")
    c.stay == Stay.Plan -> Standing(if (max > 0) "อยู่ในเครื่องนี้ บัญชีเก็บครบ $max โปรเจกต์แล้ว" else "อยู่ในเครื่องนี้")
    c.stay == Stay.Big -> Standing("อยู่ในเครื่องนี้ โปรเจกต์ใหญ่เกินที่บัญชีเก็บได้")
    state == ProjectSync.State.Offline && c.dirty -> Standing("อยู่ในเครื่องนี้ รอเชื่อมต่อ")
    c.dirty -> Standing(if (c.kept || state == ProjectSync.State.Going) "กำลังซิงก์" else "อยู่ในเครื่องนี้")
    !c.kept -> Standing("อยู่ในเครื่องนี้")
    c.stay == Stay.Storage -> Standing("ซิงก์แล้ว แต่พื้นที่ไม่พอเก็บไฟล์", bad = true)
    c.keepFiles && c.filesKept < c.files -> Standing("ซิงก์แล้ว ไฟล์ยังขึ้นไม่ครบ")
    else -> Standing("ซิงก์แล้ว")
}

/** everything of this person, the last changed first */
internal fun AccountProjects.items(): List<ShelfItem> {
    val there = sync.list.associateBy { it.id }
    val mine = lines.map { l ->
        val c = there[l.id]
        ShelfItem(l.id, l.name, l.changed, l.seconds, l.shape, coverOf(l) ?: c?.thumb, kept = l.base > 0, dirty = l.dirty, files = l.files.orEmpty().size, gaps = gaps[l.id] ?: 0, filesKept = c?.filesKept?.toInt() ?: 0, keepFiles = l.keepFiles, stay = l.stay, device = c?.device.orEmpty())
    }
    val others = sync.list.filter { c -> lines.none { it.id == c.id } }.map { it.item() }
    return (mine + others).sortedByDescending { it.changed }
}

private fun CloudProject.item() = ShelfItem(
    id, name, runCatching { Instant.parse(updatedAt).toEpochMilli() }.getOrDefault(0), duration, aspectRatio, thumb, here = false, kept = true,
    files = files.toInt(), filesKept = filesKept.toInt(), keepFiles = keepFiles, device = device,
)

internal fun AccountProjects.standingOf(id: String): Standing? = items().find { it.id == id }?.let(::standingOf)
internal fun AccountProjects.standingOf(c: ShelfItem) = standing(c, sync.state, sync.files.busy[c.id], c.id in sync.files.waiting, sync.max)
