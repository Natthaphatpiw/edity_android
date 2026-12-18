package com.edity.app.nav

import kotlinx.serialization.Serializable

/** Group E, the creator's side: งานของฉัน */
@Serializable
sealed interface HubRoute : Route {
    /** a guest reads here what the area gives */
    @Serializable data object HubHome : HubRoute
    /** [date] yyyy-MM-dd opens the calendar on that day */
    @Serializable data class Planner(val date: String? = null) : HubRoute, NeedsAccount
    /** null writes a new one: [kind] content, job or income, with [title] typed already */
    @Serializable data class PlannerItem(val id: String? = null, val date: String? = null, val kind: String = "content", val title: String = "") : HubRoute, NeedsAccount
    /** the words of one clip; null writes a script first and keeps it as an idea */
    @Serializable data class PlannerScript(val id: String? = null) : HubRoute, NeedsAccount
    @Serializable data object Videos : HubRoute, NeedsAccount
    @Serializable data class OrderVideos(val orderId: String) : HubRoute, NeedsAccount
    /** every link given to a client to check a clip */
    @Serializable data object ReviewLinks : HubRoute, NeedsAccount
    @Serializable data class VideoDetail(val id: String, val orderId: String? = null) : HubRoute, NeedsAccount
    /** a link a client checks this clip with, or the draft of an order. [replace] is the link that gets this clip as its next round */
    @Serializable data class ReviewLinkNew(val videoId: String, val replace: String? = null, val orderId: String? = null) : HubRoute, NeedsAccount
    /** [videoId] starts with adding that clip */
    @Serializable data class Portfolio(val videoId: String? = null) : HubRoute, NeedsAccount
    /** the numbers of the creator's own TikTok */
    @Serializable data object Channel : HubRoute, NeedsAccount
    @Serializable data object HubProfile : HubRoute, NeedsAccount
    @Serializable data object Services : HubRoute, NeedsAccount
    /** null writes a new service */
    @Serializable data class ServiceEdit(val id: String? = null) : HubRoute, NeedsAccount
    /** deals with own clients and invites from employers */
    @Serializable data object Deals : HubRoute, NeedsAccount
    @Serializable data object DealNew : HubRoute, NeedsAccount
    @Serializable data object HubMediaKit : HubRoute, NeedsAccount
    /** what brands wrote through the media kit */
    @Serializable data object KitBrands : HubRoute, NeedsAccount
    @Serializable data object Finance : HubRoute, NeedsAccount
    /** quotation, invoice and receipt of a job in the planner */
    @Serializable data class JobPapers(val id: String) : HubRoute, NeedsAccount
    /** has the money of a job come in, and the tax taken off it. [paid] starts with "ได้รับแล้ว" */
    @Serializable data class JobMoney(val id: String, val paid: Boolean = false) : HubRoute, NeedsAccount
    /** name, tax id and account on the papers; Edity pays out to it too */
    @Serializable data object TaxInfo : HubRoute, NeedsAccount
    @Serializable data object HubPlan : HubRoute, NeedsAccount
}
