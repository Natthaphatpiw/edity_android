package com.edity.app.market.job

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.coerceAtLeast
import com.edity.app.core.generated.EmployerPlanInfo
import com.edity.app.core.generated.EmployerProfile
import com.edity.app.core.generated.JobPost
import com.edity.app.core.generated.SmartBriefDraft
import com.edity.app.core.net.Api
import com.edity.app.core.net.ApiException
import com.edity.app.core.net.json
import com.edity.app.core.session.Session
import com.edity.app.market.Fees
import com.edity.app.market.brief
import com.edity.app.market.hire.adDays
import com.edity.app.market.order.draft
import com.edity.app.market.safeLink
import com.edity.app.market.top
import com.edity.app.nav.MarketRoute
import com.edity.app.nav.Nav
import java.time.LocalDate
import kotlin.math.round
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

/** what the person typed into the job form; `…Lines` hold one point per line */
@Serializable
internal data class JobForm(
    val brandName: String = "", val goal: String = "organic", val product: String = "", val sellingLines: String = "", val bannedLines: String = "", val mustShow: String = "", val seconds: Int = 0,
    val title: String = "", val body: String = "", val category: String = "beauty", val platforms: List<String> = listOf("tiktok"), val referenceUrl: String = "",
    val monthly: Boolean = false, val budgetMin: Double = 0.0, val budgetMax: Double = 0.0, val creatorsWanted: Double = 1.0, val followerMin: Double = 0.0, val due: String? = dayFromNow(14),
    val usageRights: String = "", val sendsProduct: Boolean = false, val deliverableLines: String = "คลิปแนวตั้ง 1 คลิป", val evergreen: Boolean = false, val threeHooks: Boolean = false,
    val adDays: Int = 0, val editableHandoff: Boolean = false, val agreement: String = "",
) {
    /** the kind of work already says how it is paid; only paid work can also be monthly */
    val dealType get() = when (goal) { "affiliate" -> "affiliate"; "barter" -> "barter"; else -> if (monthly) "retainer" else "paid" }
    val top get() = if (budgetMax > 0) budgetMax else budgetMin
    val people get() = creatorsWanted.coerceIn(1.0, 50.0)
    val reference get() = referenceUrl.trim().let { if (it.isEmpty() || safeLink(it) != null) it else "https://$it" }

    companion object {
        /** the server has no change of a posted job: an old post fills in a new one */
        fun from(j: JobPost) = j.brief.let { b ->
            JobForm(
                goal = j.goal ?: "organic", product = b.product, sellingLines = b.sellingPoints.joinToString("\n"), bannedLines = b.bannedClaims.joinToString("\n"), mustShow = b.mustShow, seconds = b.seconds,
                title = j.title, body = j.body, category = j.category, platforms = j.platforms, referenceUrl = j.referenceUrl.orEmpty(), monthly = j.dealType == "retainer", budgetMin = j.budgetMin, budgetMax = j.budgetMax,
                creatorsWanted = j.creatorsWanted.coerceAtLeast(1.0), followerMin = j.followerMin, due = j.due.takeIf { it >= dayFromNow(0) } ?: dayFromNow(14), usageRights = j.usageRights, sendsProduct = j.sendsProduct,
                deliverableLines = j.deliverables.joinToString("\n"), evergreen = j.evergreen == true, threeHooks = j.threeHooks == true, adDays = j.sparkAdsDays?.toInt() ?: 0, editableHandoff = j.editableHandoff == true,
                agreement = j.agreementText.orEmpty(),
            )
        }
    }
}

internal fun dayFromNow(days: Long) = LocalDate.now().plusDays(days).toString()

private fun String.points(most: Int, each: Int = 300) = lines().map { it.trim().take(each) }.filter { it.isNotEmpty() }.take(most)

/** the fields that can be wrong, in the order of the page, so the first wrong one is the first to show */
internal enum class JobSpot { BrandName, Product, Title, Body, Deliverables, Platforms, Reference, Budget, Due }

/** A post being written: what the person typed, what the AI added, and what is still wrong with it */
@Stable
internal class JobDraft(scope: CoroutineScope, start: JobForm) {
    @Serializable private class Profile(val employer: EmployerProfile? = null)
    @Serializable private class Plan(val current: EmployerPlanInfo = EmployerPlanInfo())
    @Serializable private class Written(val draft: SmartBriefDraft = SmartBriefDraft())
    @Serializable private class Posted(val job: JobPost = JobPost())

    private var form by mutableStateOf(start)
    /** setting it takes the message away from the fields that changed */
    var f: JobForm
        get() = form
        set(new) { val old = form; form = new; if (wrong.isNotEmpty()) wrong = wrong.filterKeys { it.of(old) == it.of(new) } }
    var wrong by mutableStateOf(emptyMap<JobSpot, String>())
        private set
    var ai by mutableStateOf<SmartBriefDraft?>(null)
        private set
    var before by mutableStateOf<JobForm?>(null)
        private set
    var employer by mutableStateOf<EmployerProfile?>(null)
        private set
    private var planFee by mutableStateOf<Double?>(null)
    val fee get() = planFee ?: Fees.now.buyerPct

    init {
        scope.launch { load() }
    }

    suspend fun load() {
        try {
            employer = Api.get<Profile>("/v1/employer/profile").employer
            planFee = Api.get<Plan>("/v1/employer/plan").current.buyerFeePct
        } catch (_: ApiException) { /* the form works without: it asks for the shop's name and counts with the usual fee */ }
    }

    /** the most this post can cost, fee included */
    val most: Double
        get() {
            if (f.top <= 0) return 0.0
            val each = f.top + if (f.editableHandoff) Fees.now.editableHandoffThb else 0.0
            return f.people * (each + round(each * fee / 100))
        }

    fun pick(goal: String) {
        // a product swap always means sending the product; a clip made for ads is no use without the right to run it
        f = f.copy(goal = goal, sendsProduct = f.sendsProduct || goal == "barter", adDays = if (goal == "ugc_ads" && f.adDays == 0) 30 else f.adDays)
        wrong = wrong - JobSpot.Budget
    }

    /** the AI's first draft. False when the product's name is missing */
    suspend fun write(): Boolean {
        if (f.product.trim().length < 2) {
            wrong = wrong + (JobSpot.Product to "ใส่ชื่อสินค้าก่อน AI จะได้เขียนถูก")
            return false
        }
        val answer = Api.post<Written>(
            "/v1/ai-tools/smart-brief",
            json(
                "productName" to f.product.trim(), "goal" to f.goal, "category" to f.category, "keyPoints" to f.sellingLines.points(20).joinToString(", "),
                "evergreen" to f.evergreen, "threeHooks" to f.threeHooks, "sparkAdsDays" to f.adDays, "editableHandoff" to f.editableHandoff,
            ),
            timeout = 90_000,
        ).draft
        before = f
        ai = answer
        wrong = emptyMap()
        f = f.copy(title = answer.title.take(100), body = answer.body.take(1500), deliverableLines = answer.deliverables.joinToString("\n").ifEmpty { f.deliverableLines })
        Session.refreshCredits()
        return true
    }

    fun undo() {
        before?.let { f = it }
        before = null
        ai = null
    }

    /** null when the post can go out, else the first field to look at */
    fun check(): JobSpot? {
        val f = f
        wrong = buildMap {
            if (employer == null && f.brandName.trim().length < 2) put(JobSpot.BrandName, "ใส่ชื่อร้านหรือแบรนด์ อย่างน้อย 2 ตัวอักษร")
            if (f.product.trim().length < 2) put(JobSpot.Product, "ใส่ชื่อสินค้าหรือบริการ")
            if (f.title.trim().length < 8) put(JobSpot.Title, "หัวข้อสั้นไป เขียนอย่างน้อย 8 ตัวอักษร ให้รู้ว่าหาครีเอเตอร์ทำอะไร")
            if (f.body.trim().length < 20) put(JobSpot.Body, "เล่าเพิ่มอีกนิด อย่างน้อย 20 ตัวอักษร")
            if (f.deliverableLines.points(8).isEmpty()) put(JobSpot.Deliverables, "ใส่อย่างน้อย 1 ข้อ")
            if (f.platforms.isEmpty()) put(JobSpot.Platforms, "เลือกอย่างน้อย 1 ช่องทาง")
            if (f.reference.isNotEmpty() && !WebAddress.matches(f.reference)) put(JobSpot.Reference, "ลิงก์นี้ใช้ไม่ได้ วางลิงก์คลิปทั้งลิงก์ หรือเว้นว่างไว้")
            if (f.dealType in listOf("paid", "retainer") && f.top <= 0) put(JobSpot.Budget, "ใส่งบที่จ่ายได้ต่อครีเอเตอร์ 1 คน")
            else if (f.budgetMax > 0 && f.budgetMin > f.budgetMax) put(JobSpot.Budget, "งบต่ำสุดมากกว่างบสูงสุด สลับตัวเลขให้ถูก")
            if (f.due == null) put(JobSpot.Due, "เลือกวันที่ต้องการให้ส่งงาน") else if (f.due < dayFromNow(0)) put(JobSpot.Due, "วันส่งงานผ่านมาแล้ว เลือกวันใหม่")
        }
        return JobSpot.entries.firstOrNull { it in wrong }
    }

    suspend fun post(): JobPost {
        val f = f
        return Api.post<Posted>(
            "/v1/market/jobs",
            json(
                "brandName" to f.brandName.trim().ifEmpty { null }, "title" to f.title.trim(), "body" to f.body.trim(), "category" to f.category, "platforms" to f.platforms,
                "budgetMin" to f.budgetMin, "budgetMax" to f.top, "followerMin" to f.followerMin, "due" to f.due, "deliverables" to f.deliverableLines.points(8, 120),
                "dealType" to f.dealType, "creatorsWanted" to f.people, "usageRights" to f.usageRights.trim(), "sendsProduct" to f.sendsProduct, "goal" to f.goal,
                "smartBrief" to json(
                    "product" to f.product.trim(), "sellingPoints" to f.sellingLines.points(20), "bannedClaims" to f.bannedLines.points(20),
                    "mustShow" to f.mustShow.trim(), "lengthSec" to f.seconds, "extra" to "",
                ),
                "evergreen" to f.evergreen, "threeHooks" to f.threeHooks, "sparkAdsDays" to f.adDays, "editableHandoff" to f.editableHandoff, "agreementText" to f.agreement.trim(),
                "referenceUrl" to f.reference.ifEmpty { null },
            ),
        ).job
    }

    private fun JobSpot.of(f: JobForm): Any? = when (this) {
        JobSpot.BrandName -> f.brandName
        JobSpot.Product -> f.product
        JobSpot.Title -> f.title
        JobSpot.Body -> f.body
        JobSpot.Deliverables -> f.deliverableLines
        JobSpot.Platforms -> f.platforms
        JobSpot.Reference -> f.referenceUrl
        JobSpot.Budget -> f.budgetMin to f.budgetMax
        JobSpot.Due -> f.due
    }

    private companion object { val WebAddress = Regex("(?i)https?://[^\\s<>\"']+\\.[^\\s<>\"']+") }
}

/** an old post on its way into the form of a new one */
private object PostAgain { var job: JobPost? = null }

/** Opens the job form with everything an old post said. Posting makes a new one */
fun Nav.postAgain(job: JobPost) {
    PostAgain.job = job
    open(MarketRoute.JobNew())
}

internal fun takePostAgain(): JobPost? = PostAgain.job.also { PostAgain.job = null }
