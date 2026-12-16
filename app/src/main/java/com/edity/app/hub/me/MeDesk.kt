package com.edity.app.hub.me

import com.edity.app.core.generated.EmployerOverview
import com.edity.app.core.generated.EmployerProfile
import com.edity.app.core.generated.HubOverview
import com.edity.app.core.generated.PlannerData
import com.edity.app.core.generated.PlannerItem
import com.edity.app.core.generated.PlannerStatuss
import com.edity.app.core.net.Api
import com.edity.app.core.net.ApiException
import com.edity.app.core.net.await
import com.edity.app.design.DuoIcon
import com.edity.app.hub.planner.Day
import com.edity.app.hub.planner.PlannerSums
import com.edity.app.hub.planner.day
import com.edity.app.hub.planner.isNew
import com.edity.app.hub.planner.late
import com.edity.app.nav.EmployerRoute
import com.edity.app.nav.HubRoute
import com.edity.app.nav.MarketRoute
import com.edity.app.nav.Route
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.serialization.Serializable

/** What the ฉัน tab knows about this person on both sides of the market. [isEmployer] is null when that could not be read */
class MeFacts(val hub: HubOverview, val isEmployer: Boolean?, val hiring: EmployerOverview?)

@Serializable
private data class MyEmployer(val employer: EmployerProfile? = null)

/** a part that could not be read leaves the others standing */
suspend fun loadMe(): MeFacts = coroutineScope {
    val mine = async { orNull { Api.get<MyEmployer>("/v1/employer/profile") } }
    val hiring = async { orNull { Api.get<EmployerOverview>("/v1/employer/overview") } }
    val hub = Api.get<HubOverview>("/v1/hub/overview")
    MeFacts(hub, mine.await()?.let { it.employer != null }, hiring.await())
}

private suspend fun <T> orNull(get: suspend () -> T): T? = try { get() } catch (_: ApiException) { null }

/** one line of "รอคุณอยู่". [presses]: this person has to do something about it, so its count is red */
class WaitingLine(val text: String, val icon: DuoIcon, val count: Int, val to: Route, val presses: Boolean = true)

/** what is waiting, most pressing first; lines with nothing in them are left out */
fun MeFacts.waiting(sums: PlannerSums?): List<WaitingLine> = listOf(
    WaitingLine("คำชวนร่วมแคมเปญรอคุณตอบ", DuoIcon.Megaphone, hub.invitesNew.toInt(), HubRoute.Deals),
    WaitingLine("แบรนด์ทักมาจากมีเดียคิท", DuoIcon.Chat, hub.inquiriesNew.toInt(), HubRoute.KitBrands),
    WaitingLine("ออเดอร์รอคุณส่งงานหรือโพสต์", DuoIcon.Briefcase, hub.ordersToDo.toInt(), HubRoute.Deals),
    WaitingLine("ออเดอร์ที่คุณจ้างรอคุณ", DuoIcon.Receipt, hiring?.ordersToDo?.toInt() ?: 0, EmployerRoute.EmployerOrders),
    WaitingLine("ข้อเสนอใหม่ในประกาศงานของคุณ", DuoIcon.Post, hiring?.proposalsNew?.toInt() ?: 0, EmployerRoute.MyJobs),
    WaitingLine("รายการในแพลนเนอร์เลยกำหนด", DuoIcon.Calendar, sums?.late?.size ?: 0, HubRoute.Planner()),
    WaitingLine("งานที่โพสต์แล้วเกิน 15 วัน ยังไม่ได้รับเงิน", DuoIcon.Coin, hub.overduePayments.toInt(), HubRoute.Finance),
    WaitingLine("ประกาศงานเปิดรับในหมวดของคุณ", DuoIcon.Search, hub.jobsForMe.toInt(), MarketRoute.Work(), presses = false),
    WaitingLine("ข้อเสนอที่ยื่นไป รอนายจ้างตอบ", DuoIcon.Clock, hub.proposalsWaiting.toInt(), MarketRoute.Work(), presses = false),
).filter { it.count > 0 }

/** the next days in the planner */
fun PlannerData.upcoming(): List<PlannerItem> =
    items.filter { i -> i.day.let { it != null && it >= Day.today } && i.status != PlannerStatuss.POSTED && !i.isNew }.sortedWith(compareBy({ it.day }, { it.time ?: "99" })).take(5)

/** the one thing a creator does next, from where they stand. [missing] are the profile fields still empty */
class MeStep(val title: String, val text: String, val button: String, val to: Route, val missing: List<String>? = null)

fun HubOverview.step(): MeStep? {
    val fresh = profile.missing.size == 4
    if (profile.status != "published") return MeStep(
        if (profile.status == "none" || fresh) "ลงทะเบียนครีเอเตอร์" else "กรอกโปรไฟล์ให้ครบ แล้วเปิดให้นายจ้างเห็น",
        "โปรไฟล์คือสิ่งที่นายจ้างใช้ตัดสินใจ กรอกครั้งเดียว ใช้ได้ทั้งตอนขายบริการและตอนยื่นข้อเสนองาน",
        if (fresh) "เริ่มลงทะเบียน" else "กรอกต่อ", HubRoute.HubProfile, if (fresh) null else profile.missing,
    )
    if (services.published > 0) return null
    val draft = services.draft > 0
    return MeStep(
        if (draft) "บริการของคุณยังเป็นฉบับร่าง" else "ลงบริการแรกของคุณ", "ตั้งแพ็กเกจและราคา นายจ้างที่เจอโปรไฟล์จะสั่งงานได้เลย ไม่ต้องคุยราคากันใหม่ทุกครั้ง",
        if (draft) "ไปเปิดขาย" else "ลงบริการ", if (draft) HubRoute.Services else HubRoute.ServiceEdit(),
    )
}
