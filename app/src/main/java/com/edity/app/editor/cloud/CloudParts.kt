package com.edity.app.editor.cloud

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.edity.app.core.AppConfig
import com.edity.app.core.Online
import com.edity.app.core.format.fileSize
import com.edity.app.core.state.Action
import com.edity.app.design.LinkButton
import com.edity.app.design.LocalSignIn
import com.edity.app.design.Notice
import com.edity.app.design.Palette
import com.edity.app.design.ProgressBar
import com.edity.app.design.SwitchRow
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.editor.media.AccountProjects
import com.edity.app.editor.media.ProjectShelf
import com.edity.app.nav.HubRoute
import com.edity.app.nav.LocalNav
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** the one setting of the sync: films may take mobile data too. Timelines are small and always go */
@Composable
internal fun MobileDataRow(modifier: Modifier = Modifier) = SwitchRow(
    "ซิงก์ผ่านเน็ตมือถือด้วย", FileLine.overMobile,
    { FileLine.overMobile = it; ProjectShelf.current.sync.lineChanged(Online.now) },
    modifier, sub = if (FileLine.overMobile) "ไฟล์วิดีโอ รูป และเสียงใช้เน็ตมือถือด้วย" else "ไฟล์วิดีโอ รูป และเสียงรอจนต่อ Wi-Fi",
)

/** a guest's projects stay on the phone */
@Composable
internal fun GuestNote(modifier: Modifier = Modifier) =
    Notice("เข้าสู่ระบบแล้วโปรเจกต์ใหม่จะซิงก์เข้าบัญชี เปิดต่อบนเว็บหรือเครื่องอื่นได้", modifier, action = "เข้าสู่ระบบ", onAction = LocalSignIn.current)

/** How a project stands, and whether its footage goes to the account too. For the project that is open; [work] runs the switch */
@Composable
internal fun KeepingPart(shelf: AccountProjects, c: ShelfItem, work: Action) = Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
    val nav = LocalNav.current
    val busy = shelf.sync.files.busy[c.id]
    val now = shelf.standingOf(c)
    Text(now.text, style = if (now.bad) Type.Sm.medium else Type.Sm, color = if (now.bad) Palette.Bad else Palette.Ink2)
    if (busy != null) ProgressBar(busy.pct / 100f, label = if (busy.up) "กำลังอัปโหลดไฟล์เข้าบัญชี" else "กำลังโหลดไฟล์จากบัญชี")
    if ((c.stay == Stay.Plan || c.stay == Stay.Storage) && AppConfig.now.features.digitalSales) LinkButton("ดูแพ็กเกจที่เก็บได้มากกว่านี้", { nav.open(HubRoute.HubPlan) })
    if (shelf.sync.state == ProjectSync.State.Off || c.files == 0 || c.stay == Stay.Plan || c.stay == Stay.Big) return@Column
    val bytes by produceState(0L, c.files, c.gaps) { value = withContext(Dispatchers.IO) { shelf.line(c.id)?.files.orEmpty().sumOf { shelf.media.file(it)?.length() ?: 0 } } }
    val size = if (bytes > 0) " ${fileSize(bytes.toDouble())}" else ""
    SwitchRow(
        "เก็บไฟล์บนคลาวด์", c.keepFiles, { on -> work.run { shelf.sync.keepFiles(c.id, on) } },
        sub = if (c.keepFiles) "วิดีโอ รูป และเสียง$size เปิดต่อบนเครื่องอื่นได้ครบ นับในพื้นที่ของบัญชี" else "ซิงก์เฉพาะไทม์ไลน์ เครื่องอื่นต้องเลือกไฟล์ใส่เอง${if (size.isEmpty()) "" else " ไฟล์รวม$size"}",
    )
    if (c.keepFiles) MobileDataRow()
}
