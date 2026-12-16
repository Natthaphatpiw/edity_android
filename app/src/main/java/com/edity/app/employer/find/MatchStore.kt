package com.edity.app.employer.find

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.edity.app.core.generated.MatchRequest
import com.edity.app.core.generated.MatchResponse
import com.edity.app.core.net.Api
import com.edity.app.core.net.asJson
import com.edity.app.core.session.Session
import com.edity.app.core.store.Store
import kotlinx.serialization.Serializable

/** The last answer of "ให้ AI ช่วยหา", kept on this phone, so going to a profile and back does not lose it */
object MatchStore {
    @Serializable data class Kept(val uid: String, val request: MatchRequest, val answer: MatchResponse)

    private var saved by Store.json<Kept>("employer.match")
    private var kept by mutableStateOf(saved)
    /** of the account that is signed in now */
    val last get() = kept?.takeIf { it.uid == Session.user?.id }

    suspend fun find(r: MatchRequest) = keep(Kept(Session.user?.id.orEmpty(), r, Api.post("/v1/employer/match", r.asJson(), timeout = 90_000)))

    fun clear() = keep(null)

    private fun keep(k: Kept?) { kept = k; saved = k }
}

internal object MatchLimits {
    const val BriefMin = 20
    const val BriefMax = 1500
    val followers = listOf(0 to "ไม่กำหนด", 1_000 to "1 พันขึ้นไป", 10_000 to "1 หมื่นขึ้นไป", 50_000 to "5 หมื่นขึ้นไป", 100_000 to "1 แสนขึ้นไป")
    val examples = listOf(
        "เซรั่มสำหรับผิวแพ้ง่าย" to "ขายเซรั่มวิตามินซีสำหรับผิวแพ้ง่าย ลูกค้าเป็นผู้หญิงวัยทำงานอายุ 25-34 อยากได้คลิปรีวิวใช้จริง 7 วัน พูดตรง ๆ ลง TikTok พร้อมปักตะกร้า",
        "ขนมคลีนส่งทั่วประเทศ" to "ร้านขนมคลีนโปรตีนสูง ส่งทั่วประเทศ ลูกค้าเป็นคนออกกำลังกายและคนคุมน้ำหนัก อยากได้คลิปแกะกล่องชิมจริง บอกรสชาติตามจริง ยาวไม่เกิน 45 วินาที",
        "ที่นอนสัตว์เลี้ยง" to "ขายที่นอนสัตว์เลี้ยงถอดซักได้ ลูกค้าเป็นคนเลี้ยงหมาแมวในคอนโด อยากได้คลิปเล่าเรื่องน้องใช้จริงที่บ้าน โทนอบอุ่น ลง Instagram และ TikTok",
    )
}
