package com.edity.app.nav

import kotlinx.serialization.Serializable

/** Group D: jobs, hiring, orders */
@Serializable
sealed interface MarketRoute : Route {
    /** tab งาน: รับงาน and จ้างงาน */
    @Serializable data class Work(val hire: Boolean = false, val category: String? = null) : MarketRoute
    /** tab แชท: one row per order */
    @Serializable data object Chats : MarketRoute

    @Serializable data class JobDetail(val id: String) : MarketRoute
    @Serializable data class JobProposal(val jobId: String) : MarketRoute, NeedsAccount
    /** [creatorId] keeps the creator who should be asked first */
    @Serializable data class JobNew(val creatorId: String? = null) : MarketRoute, NeedsAccount
    @Serializable data object ForCreators : MarketRoute
    @Serializable data object ForBrands : MarketRoute

    @Serializable data class ServiceDetail(val id: String) : MarketRoute
    @Serializable data class CreatorDetail(val id: String) : MarketRoute
    /** a creator's public media kit, /m/<handle> */
    @Serializable data class MediaKit(val handle: String) : MarketRoute

    @Serializable data class OrderRoom(val id: String) : MarketRoute, NeedsAccount
    /** pays for something: kind and what it is for, as POST /v1/payments/checkout takes them */
    @Serializable data class Checkout(val kind: String, val target: String? = null) : MarketRoute, NeedsAccount
    /** a deal a creator sent to their own client, /deal/<token>: readable without an account */
    @Serializable data class DealLink(val token: String) : MarketRoute
    /** a clip to look at and comment on, /review/<token>: no account needed */
    @Serializable data class ReviewRoom(val token: String) : MarketRoute
}
