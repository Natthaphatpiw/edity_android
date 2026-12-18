package com.edity.app.market.job

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.coerceAtLeast
import androidx.core.net.toUri
import com.edity.app.core.format.baht
import com.edity.app.core.format.count
import com.edity.app.core.format.thDate
import com.edity.app.core.format.whole
import com.edity.app.core.generated.EmployerProfile
import com.edity.app.core.generated.JobPost
import com.edity.app.core.generated.JobPostEmployer
import com.edity.app.core.generated.JobTextDraft
import com.edity.app.core.generated.Labels
import com.edity.app.core.generated.SmartBriefDraft
import com.edity.app.core.media.Picked
import com.edity.app.core.net.Api
import com.edity.app.core.net.ApiException
import com.edity.app.core.net.json
import com.edity.app.core.session.Session
import com.edity.app.employer.EmployerPlanState
import com.edity.app.make.cut.Ai
import com.edity.app.market.Fees
import com.edity.app.market.brief
import com.edity.app.market.hire.adDays
import com.edity.app.market.order.draft
import com.edity.app.market.safeLink
import com.edity.app.market.top
import com.edity.app.nav.MarketRoute
import com.edity.app.nav.Nav
import com.edity.app.shared.Check
import com.edity.app.shared.sendPicture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import java.time.LocalDate
import java.util.UUID
import kotlin.math.round

/** what the person typed into the job form; `…Lines` hold one point per line */
@Serializable
internal data class JobForm(
    val brandName: String = "", val goal: String = "organic", val product: String = "", val sellingLines: String = "", val bannedLines: String = "", val mustShow: String = "", val seconds: Int = 0,
    val title: String = "", val body: String = "", val category: String = "beauty", val platforms: List<String> = listOf("tiktok"), val referenceUrl: String = "",
    val monthly: Boolean = false, val budgetMin: Double = 0.0, val budgetMax: Double = 0.0, val creatorsWanted: Double = 1.0, val followerMin: Double = 0.0, val due: String? = dayFromNow(14),
    val usageRights: String = "", val sendsProduct: Boolean = false, val deliverableLines: String = "คลิปแนวตั้ง 1 คลิป", val evergreen: Boolean = false, val threeHooks: Boolean = false,
    val adDays: Int = 0, val editableHandoff: Boolean = false, val agreement: String = "", val pictures: List<PostPicture> = emptyList(),
) {
    /** the kind of work already says how it is paid; only paid work can also be monthly */
    val dealType get() = when (goal) { "affiliate" -> "affiliate"; "barter" -> "barter"; else -> if (monthly) "retainer" else "paid" }
    val top get() = if (budgetMax > 0) budgetMax else budgetMin
    val people get() = creatorsWanted.coerceIn(1.0, 50.0)
    val deliverables get() = deliverableLines.points(8)
    val reference get() = referenceUrl.trim().let { if (it.isEmpty() || safeLink(it) != null) it else "https://$it" }

    /** what an old post says goes into its fields; what it does not say stays as it is */
    fun with(d: JobTextDraft) = copy(
        title = d.title.take(MaxTitle).ifBlank { title }, body = d.body.take(MaxBody).ifBlank { body }, category = d.category ?: category, platforms = d.platforms.ifEmpty { platforms },
        deliverableLines = d.deliverables.joinToString("\n").ifBlank { deliverableLines }, budgetMin = d.budgetMin?.takeIf { it > 0 } ?: budgetMin, budgetMax = d.budgetMax?.takeIf { it > 0 } ?: budgetMax,
        creatorsWanted = d.creatorsWanted?.takeIf { it > 0 } ?: creatorsWanted, followerMin = d.followerMin?.takeIf { it > 0 } ?: followerMin, due = d.due?.takeIf { it >= dayFromNow(0) } ?: due,
        goal = d.dealType.takeIf { it == "affiliate" || it == "barter" } ?: goal, monthly = d.dealType == "retainer", sendsProduct = d.dealType == "barter" || (d.sendsProduct ?: sendsProduct),
    )

    /** one fact of the post in a few words, for its chip */
    fun words(part: JobPart) = when (part) {
        JobPart.Product -> product.trim().ifEmpty { "ยังไม่ได้ใส่" }
        JobPart.Goal -> Labels.jobGoal[goal].orEmpty()
        JobPart.Budget -> if (top <= 0) "ยังไม่ได้ใส่" else if (budgetMin > 0 && budgetMin < top) "${baht(budgetMin)} ถึง ${baht(top)}" else baht(top)
        JobPart.People -> "${people.whole} คน"
        JobPart.Due -> due?.let { thDate(it) } ?: "ยังไม่ได้เลือก"
        JobPart.Platforms -> platforms.joinToString(", ") { Labels.platforms[it] ?: it }.ifEmpty { "ยังไม่ได้เลือก" }
        JobPart.Followers -> if (followerMin > 0) "${count(followerMin)} ขึ้นไป" else "ไม่กำหนด"
    }

    /** the post as creators will see it, with a line in place of what is still missing */
    fun preview(shop: EmployerProfile?) = JobPost(
        brandName = shop?.name ?: brandName.trim().ifEmpty { "ชื่อร้านหรือแบรนด์" }, employer = shop?.let { JobPostEmployer(it.id, it.name, it.verified, it.kind, it.logo) },
        title = title.trim().ifEmpty { "หัวข้อประกาศ" }, body = body.trim().ifEmpty { "รายละเอียดที่คุณเขียนจะขึ้นตรงนี้" }, images = pictures.map { it.local }, category = category, platforms = platforms,
        budgetMin = budgetMin, budgetMax = top, followerMin = followerMin, due = due.orEmpty(), status = "open", createdAt = dayFromNow(0), dealType = dealType, creatorsWanted = people,
        sendsProduct = sendsProduct, goal = goal, sparkAdsDays = adDays.toDouble(),
    )

    companion object {
        const val MaxTitle = 100
        const val MaxBody = 1500
        const val MaxPictures = 4

        /** the server has no change of a posted job: an old post fills in a new one */
        fun from(j: JobPost) = j.brief.let { b ->
            JobForm(
                goal = j.goal ?: "organic", product = b.product, sellingLines = b.sellingPoints.joinToString("\n"), bannedLines = b.bannedClaims.joinToString("\n"), mustShow = b.mustShow, seconds = b.seconds,
                title = j.title, body = j.body, category = j.category, platforms = j.platforms, referenceUrl = j.referenceUrl.orEmpty(), monthly = j.dealType == "retainer", budgetMin = j.budgetMin, budgetMax = j.budgetMax,
                creatorsWanted = j.creatorsWanted.coerceAtLeast(1.0), followerMin = j.followerMin, due = j.due.takeIf { it >= dayFromNow(0) } ?: dayFromNow(14), usageRights = j.usageRights, sendsProduct = j.sendsProduct,
                deliverableLines = j.deliverables.joinToString("\n"), evergreen = j.evergreen == true, threeHooks = j.threeHooks == true, adDays = j.sparkAdsDays?.toInt() ?: 0, editableHandoff = j.editableHandoff == true,
                agreement = j.agreementText.orEmpty(), pictures = j.images.map { PostPicture(it, it, "", url = it) },
            )
        }
    }
}

internal fun dayFromNow(days: Long) = LocalDate.now().plusDays(days).toString()

private fun String.points(most: Int, each: Int = 300) = lines().map { it.trim().take(each) }.filter { it.isNotEmpty() }.take(most)

/** the facts under a post: each is a chip that opens what changes it */
internal enum class JobPart(val title: String) { Product("สินค้า"), Goal("งาน"), Budget("งบ"), People("รับ"), Due("ส่งงาน"), Platforms("ลงที่"), Followers("ผู้ติดตาม") }

/** The fields that can be wrong, in the order of the page, so the first wrong one is the first to show. [part] is the chip it waits behind, [more] the folded settings */
internal enum class JobSpot(val part: JobPart? = null, val more: Boolean = false) {
    BrandName, Title, Body, Product(JobPart.Product), Budget(JobPart.Budget), Due(JobPart.Due), Platforms(JobPart.Platforms), Deliverables(more = true), Reference(more = true)
}

/** A post being written: what the person typed, what the AI added, and what is still wrong with it */
@Stable
internal class JobDraft(private val scope: CoroutineScope, start: JobForm) {
    @Serializable private class Profile(val employer: EmployerProfile? = null)
    @Serializable private class Written(val draft: SmartBriefDraft = SmartBriefDraft())
    @Serializable private class Read(val draft: JobTextDraft = JobTextDraft())
    @Serializable private class Posted(val job: JobPost = JobPost())

    private var form by mutableStateOf(start)
    var f: JobForm
        get() = form
        set(new) { if (new.product != form.product) needsName = false; form = new }
    /** the button was pressed: from then on every field says what is wrong with it, not only those that were left */
    var asked by mutableStateOf(false)
        private set
    /** the AI was asked to write before it knows about what */
    var needsName by mutableStateOf(false)
        private set
    /** the chip that is open, one at a time, and the folded settings */
    var part by mutableStateOf<JobPart?>(JobPart.Product)
    var more by mutableStateOf(false)
    var ai by mutableStateOf<SmartBriefDraft?>(null)
        private set
    /** the fields came from an old post */
    var read by mutableStateOf(false)
        private set
    /** the same words again are the same piece of work, and paid once */
    private var reading = "" to ""
    var before by mutableStateOf<JobForm?>(null)
        private set
    var employer by mutableStateOf<EmployerProfile?>(null)
        private set
    private var planFee by mutableStateOf<Double?>(null)
    val fee get() = planFee ?: Fees.now.buyerPct

    init {
        scope.launch { load() }
        // on their way when the app was closed
        form.pictures.filter { it.url == null }.forEach(::send)
    }

    fun add(photos: List<Picked>) {
        val new = photos.take(JobForm.MaxPictures - f.pictures.size).map { PostPicture(UUID.randomUUID().toString(), it.uri.toString(), it.name) }
        f = f.copy(pictures = f.pictures + new)
        new.forEach(::send)
    }

    fun drop(p: PostPicture) { f = f.copy(pictures = f.pictures.filter { it.key != p.key }) }

    fun send(p: PostPicture) {
        fun put(change: PostPicture.() -> PostPicture) { f = f.copy(pictures = f.pictures.map { if (it.key == p.key) it.change() else it }) }
        put { copy(error = null) }
        scope.launch {
            try {
                val url = sendPicture(Picked.of(p.local.toUri()))
                put { copy(url = url) }
            } catch (e: ApiException) {
                put { copy(error = e.message) }
            }
        }
    }

    suspend fun load() {
        try {
            employer = Api.get<Profile>("/v1/employer/profile").employer
            planFee = Api.get<EmployerPlanState>("/v1/employer/plan").let { it.plans[it.plan]?.buyerFeePct }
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
    }

    /** the AI's first draft. False when the product's name is missing */
    suspend fun write(): Boolean {
        if (f.product.trim().length < 2) {
            needsName = true
            part = JobPart.Product
            return false
        }
        val answer = Api.post<Written>(
            "/v1/ai-tools/smart-brief",
            json(
                "productName" to f.product.trim(), "goal" to f.goal, "category" to f.category, "keyPoints" to f.sellingLines.points(20).joinToString(", "),
                "evergreen" to f.evergreen, "threeHooks" to f.threeHooks, "sparkAdsDays" to f.adDays, "editableHandoff" to f.editableHandoff,
            ),
            timeout = 90,
        ).draft
        before = f
        ai = answer
        read = false
        asked = false
        f = f.copy(title = answer.title.take(JobForm.MaxTitle), body = answer.body.take(JobForm.MaxBody), deliverableLines = answer.deliverables.joinToString("\n").ifEmpty { f.deliverableLines })
        Session.refreshCredits()
        return true
    }

    /** an old post, taken apart into the fields */
    suspend fun readOld(text: String) {
        val words = text.trim()
        if (reading.first != words) reading = words to Ai.newRun()
        val answer = Api.post<Read>("/v1/ai-tools/job-from-text", json("text" to words), headers = mapOf("X-Edity-Run" to reading.second, "X-Edity-Step" to "job-text"), timeout = 90).draft
        before = f
        ai = null
        read = true
        asked = false
        f = f.with(answer)
        Session.refreshCredits()
    }

    fun undo() {
        // pictures are not the AI's: the ones put in since then stay
        before?.let { f = it.copy(pictures = f.pictures) }
        before = null
        ai = null
        read = false
    }

    /** null when the post can go out, else the first field to look at */
    fun check(): JobSpot? {
        asked = true
        val wrong = wrong
        val spots = JobSpot.entries.filter { it in wrong }
        spots.firstNotNullOfOrNull { it.part }?.let { part = it }
        if (spots.any { it.more }) more = true
        return spots.firstOrNull()
    }

    /** why the pictures hold the post up */
    val picturesWait get() = when {
        f.pictures.any { it.error != null } -> "มีรูปที่อัปโหลดไม่สำเร็จ กดลองใหม่หรือเอารูปนั้นออก"
        f.pictures.any { it.url == null } -> "รูปยังอัปโหลดไม่เสร็จ รอสักครู่แล้วกดอีกครั้ง"
        else -> null
    }

    fun rule(s: JobSpot): Check = { wrong[s] }
    /** for what is not a text field */
    fun said(s: JobSpot) = wrong[s].takeIf { asked }

    /** everything that is still wrong, whether it is said yet or not */
    val wrong: Map<JobSpot, String> get() {
        val f = f
        return buildMap {
            if (employer == null && f.brandName.trim().length < 2) put(JobSpot.BrandName, "ใส่ชื่อร้านหรือแบรนด์ อย่างน้อย 2 ตัวอักษร")
            if (f.product.trim().length < 2) put(JobSpot.Product, "ใส่ชื่อสินค้าหรือบริการ")
            if (f.title.trim().length < 8) put(JobSpot.Title, "หัวข้อสั้นไป เขียนอย่างน้อย 8 ตัวอักษร ให้รู้ว่าหาครีเอเตอร์ทำอะไร")
            if (f.body.trim().length < 20) put(JobSpot.Body, "เล่าเพิ่มอีกนิด อย่างน้อย 20 ตัวอักษร")
            if (f.deliverables.isEmpty()) put(JobSpot.Deliverables, "ใส่อย่างน้อย 1 ข้อ")
            if (f.platforms.isEmpty()) put(JobSpot.Platforms, "เลือกอย่างน้อย 1 ช่องทาง")
            if (f.reference.isNotEmpty() && !WebAddress.matches(f.reference)) put(JobSpot.Reference, "ลิงก์นี้ใช้ไม่ได้ วางลิงก์คลิปทั้งลิงก์ หรือเว้นว่างไว้")
            if (f.dealType in listOf("paid", "retainer") && f.top <= 0) put(JobSpot.Budget, "ใส่งบที่จ่ายได้ต่อครีเอเตอร์ 1 คน")
            else if (f.budgetMax > 0 && f.budgetMin > f.budgetMax) put(JobSpot.Budget, "งบต่ำสุดมากกว่างบสูงสุด สลับตัวเลขให้ถูก")
            if (f.due == null) put(JobSpot.Due, "เลือกวันที่ต้องการให้ส่งงาน") else if (f.due < dayFromNow(0)) put(JobSpot.Due, "วันส่งงานผ่านมาแล้ว เลือกวันใหม่")
        }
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
                "referenceUrl" to f.reference.ifEmpty { null }, "images" to f.pictures.mapNotNull { it.url },
            ),
        ).job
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
