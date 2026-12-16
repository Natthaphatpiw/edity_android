package com.edity.app.nav

import kotlinx.serialization.Serializable

/** Group E, the employer's side: พื้นที่นายจ้าง */
@Serializable
sealed interface EmployerRoute : Route {
    /** a guest reads here what the area gives */
    @Serializable data object EmployerHome : EmployerRoute
    @Serializable data object Find : EmployerRoute, NeedsAccount
    /** the last answer of "ให้ AI ช่วยหา" */
    @Serializable data object MatchResults : EmployerRoute, NeedsAccount
    @Serializable data object Saved : EmployerRoute, NeedsAccount
    @Serializable data object MyJobs : EmployerRoute, NeedsAccount
    @Serializable data object Campaigns : EmployerRoute, NeedsAccount
    @Serializable data class Campaign(val id: String) : EmployerRoute, NeedsAccount
    /** [packOrderId]: runs on a clip pack that is already paid for */
    @Serializable data class CampaignNew(val packOrderId: String? = null) : EmployerRoute, NeedsAccount
    @Serializable data class CampaignEdit(val id: String) : EmployerRoute, NeedsAccount
    @Serializable data class CampaignInvite(val id: String) : EmployerRoute, NeedsAccount
    @Serializable data object Packs : EmployerRoute, NeedsAccount
    @Serializable data object EmployerOrders : EmployerRoute, NeedsAccount
    @Serializable data object EmployerPlan : EmployerRoute, NeedsAccount
    @Serializable data object EmployerProfile : EmployerRoute, NeedsAccount
}
