package com.edity.app.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.edity.app.BuildConfig
import com.edity.app.core.format.number
import com.edity.app.core.session.Session
import com.edity.app.design.AskDialog
import com.edity.app.design.Avatar
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.DuoIcon
import com.edity.app.design.EdityCard
import com.edity.app.design.EmptyState
import com.edity.app.design.Hairline
import com.edity.app.design.ListRow
import com.edity.app.design.Page
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.SectionHead
import com.edity.app.design.Space
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.nav.AccountRoute
import com.edity.app.nav.LocalNav
import com.edity.app.nav.StartRoute

/** Everything about the account itself, grouped: who you are, how you get in, what Edity keeps, the papers, the way out */
@Composable
fun SettingsScreen() {
    val nav = LocalNav.current
    var leaving by remember { mutableStateOf(false) }
    val u = Session.user
    Page("ตั้งค่าบัญชี", gap = 6.dp) {
        if (u != null) {
            item(key = "who") {
                Row(Modifier.padding(horizontal = 4.dp, vertical = 4.dp).semantics(mergeDescendants = true) {}, horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Avatar(u.name, u.image, size = 60.dp)
                    Column(Modifier.weight(1f)) {
                        Text(u.name, style = Type.Xl, maxLines = 1)
                        Text(u.email, style = Type.Sm, color = Palette.N700, maxLines = 1)
                    }
                }
            }
            group("โปรไฟล์") {
                SettingLine("รูปและชื่อที่แสดง", u.name, DuoIcon.User) { nav.open(AccountRoute.ChangeName) }
                Hairline()
                SettingLine("อีเมล", u.email, DuoIcon.Send) { nav.open(AccountRoute.ChangeEmail) }
            }
            group("การเข้าสู่ระบบ") {
                SettingLine("รหัสผ่าน", null, DuoIcon.Shield) { nav.open(AccountRoute.ChangePassword) }
                Hairline()
                SettingLine("อุปกรณ์ที่เข้าสู่ระบบอยู่", null, DuoIcon.Screen) { nav.open(AccountRoute.Devices) }
                Hairline()
                SettingLine("วิธีเข้าสู่ระบบที่เชื่อมไว้", null, DuoIcon.Link) { nav.open(AccountRoute.LinkedAccounts) }
            }
            group("การแจ้งเตือน") { PushPreferences() }
            group("ความเป็นส่วนตัว") { SettingLine("คนที่บล็อกไว้", null, DuoIcon.Users) { nav.open(AccountRoute.Blocked) } }
            group("Edity ของคุณ") {
                SettingLine("เครดิต", if (u.status == "trial") "ทดลองใช้ฟรี" else "${number(u.credits)} เครดิต", DuoIcon.Wallet) { nav.open(AccountRoute.Credits) }
                Hairline()
                SettingLine("สิ่งที่ AI จำเกี่ยวกับคุณ", null, DuoIcon.Checklist) { nav.open(AccountRoute.Memory) }
                Hairline()
                SettingLine("เทมเพลตของฉัน", null, DuoIcon.Templates) { nav.open(AccountRoute.MyTemplates) }
            }
        } else item(key = "guest") { EdityCard { EmptyState("ยังไม่ได้เข้าสู่ระบบ", icon = DuoIcon.User, action = "เข้าสู่ระบบ", onAction = { nav.open(StartRoute.SignIn()) }) } }
        group("เกี่ยวกับ Edity") {
            SettingLine("ข้อตกลงการใช้งาน", null, DuoIcon.Receipt) { nav.open(AccountRoute.Terms) }
            Hairline()
            SettingLine("นโยบายความเป็นส่วนตัว", null, DuoIcon.Card) { nav.open(AccountRoute.Privacy) }
            Hairline()
            SettingLine("ช่วยเหลือและติดต่อ", "รุ่น ${BuildConfig.VERSION_NAME}", DuoIcon.Help) { nav.open(AccountRoute.Support) }
        }
        if (u != null) item(key = "out") {
            Column(Modifier.padding(top = 18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PillButton("ออกจากระบบ", { leaving = true }, Modifier.fillMaxWidth(), kind = ButtonKind.Line, size = ButtonSize.Large)
                PillButton("ลบบัญชี", { nav.open(AccountRoute.DeleteAccount) }, Modifier.fillMaxWidth(), kind = ButtonKind.Danger)
            }
        }
    }
    AskDialog(leaving, { leaving = false }, "ออกจากระบบเครื่องนี้?", "ออกจากระบบ", { leaving = false; nav.signOut() }, kind = ButtonKind.Delete)
}

private fun LazyListScope.group(title: String, lines: @Composable ColumnScope.() -> Unit) {
    item(key = title) {
        Column {
            SectionHead(title)
            EdityCard(padding = PaddingValues(horizontal = Space.card, vertical = 4.dp), content = lines)
        }
    }
}

@Composable
private fun SettingLine(title: String, value: String?, icon: DuoIcon, onClick: () -> Unit) = ListRow(title, sub = value, icon = icon, onClick = onClick)
