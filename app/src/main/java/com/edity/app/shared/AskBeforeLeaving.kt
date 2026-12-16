package com.edity.app.shared

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.edity.app.design.AskDialog
import com.edity.app.design.BackHandler
import com.edity.app.design.ButtonKind
import com.edity.app.nav.LocalNav

/**
 * Keeps a form open until its changes are saved or given up: back, by gesture or button, asks first.
 * Returns what the page's back button does: `Page(…, onBack = askBeforeLeaving(form.changed))`.
 */
@Composable
fun askBeforeLeaving(changed: Boolean, title: String = "ที่แก้ไว้ยังไม่ได้บันทึก", leave: String = "ออกโดยไม่บันทึก", stay: String = "แก้ต่อ"): () -> Unit {
    val nav = LocalNav.current
    var ask by rememberSaveable { mutableStateOf(false) }
    BackHandler(changed) { ask = true }
    AskDialog(ask, { ask = false }, title, leave, { ask = false; nav.back() }, kind = ButtonKind.Danger, cancel = stay)
    return { if (changed) ask = true else nav.back() }
}
