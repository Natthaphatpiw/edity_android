package com.edity.app.shared

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.edity.app.core.generated.ScriptComplianceFlag
import com.edity.app.core.net.Api
import com.edity.app.core.net.ApiException
import com.edity.app.core.net.json
import com.edity.app.core.session.Session
import com.edity.app.design.Corner
import com.edity.app.design.Palette
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.semibold
import kotlinx.coroutines.delay
import kotlinx.serialization.Serializable

/**
 * Words that get health, beauty and food ads into trouble, looked for while typing in a list on the server.
 * No AI and no credits, so a check that fails simply shows nothing.
 */
@Composable
fun ComplianceHints(text: String, modifier: Modifier = Modifier) {
    val clean = text.trim().take(4000)
    var found by remember { mutableStateOf(emptyList<ScriptComplianceFlag>()) }
    LaunchedEffect(clean) {
        if (clean.length < 4 || !Session.signedIn) return@LaunchedEffect
        delay(700)
        found = try { Api.post<ComplianceAnswer>("/v1/ai-tools/compliance", json("text" to clean)).flags } catch (_: ApiException) { return@LaunchedEffect }
    }
    val shown = found.filter { it.phrase in clean }
    if (shown.isEmpty()) return
    Column(modifier.fillMaxWidth().background(Palette.WarnTint, Corner.field).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("คำเหล่านี้เสี่ยงผิดกฎโฆษณา", style = Type.Sm.semibold, color = Palette.Warn)
        shown.forEach { f ->
            Text(
                buildAnnotatedString {
                    withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append("“${f.phrase}” ") }
                    append(f.reason)
                    if (f.safeAlternative.isNotEmpty()) append(" ลองใช้: ${f.safeAlternative}")
                },
                style = Type.Sm, color = Palette.Warn,
            )
        }
        Text("เช็กจากรายการคำที่พบบ่อย ไม่ใช่การรับรองจาก อย.", style = Type.Xs, color = Palette.Warn)
    }
}

@Serializable
data class ComplianceAnswer(val flags: List<ScriptComplianceFlag> = emptyList(), val safeScore: Double = 100.0)
