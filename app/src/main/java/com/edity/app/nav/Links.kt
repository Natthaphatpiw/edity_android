package com.edity.app.nav

import android.net.Uri
import com.edity.app.BuildConfig
import com.edity.app.core.Hosts

/**
 * Which screen an address opens: https://www.edityaicreate.com/jobs/<id>, or edity://jobs/<id> with the same paths.
 * To share a screen, share its address on the web host.
 */
fun routeOf(link: Uri): Route? {
    val own = link.scheme == "edity"
    if (!own && link.host !in Hosts.links) return null
    // edity://jobs/1 has "jobs" as its host
    val p = (if (own) listOfNotNull(link.host?.takeIf { it.isNotEmpty() }) else emptyList()) + link.pathSegments.filter { it.isNotEmpty() }
    val id = p.getOrNull(1)
    fun String.validId() = matches(Regex("[A-Za-z0-9_-]{1,128}"))
    fun param(name: String) = link.getQueryParameter(name)?.takeIf { it.validId() }
    // An invalid order must never silently turn a handoff into an unrelated upload.
    val order = param("order")
    if (link.getQueryParameter("order") != null && order == null) return null
    return when (p.firstOrNull()) {
        null -> MakeRoute.Home
        "jobs" -> when (id) { null -> MarketRoute.Work(); "new" -> MarketRoute.JobNew(); else -> MarketRoute.JobDetail(id) }
        "hire" -> when (id) {
            "services" -> p.getOrNull(2)?.let(MarketRoute::ServiceDetail)
            "creators" -> p.getOrNull(2)?.let(MarketRoute::CreatorDetail)
            else -> MarketRoute.Work(hire = true)
        }
        "for-creators" -> MarketRoute.ForCreators
        "for-brands" -> MarketRoute.ForBrands
        "templates" -> when (id) { null -> MakeRoute.Templates(category = param("cat"), styles = param("tab") == "styles"); "new" -> MakeRoute.TemplateNew; else -> MakeRoute.TemplateDetail(id) }
        "orders" -> id?.let(MarketRoute::OrderRoom)
        "deal" -> id?.let(MarketRoute::DealLink)
        "review" -> id?.let(MarketRoute::ReviewRoom)
        "m" -> id?.let(MarketRoute::MediaKit)
        "studio" -> MakeRoute.Studio(reference = param("mode") == "reference", orderId = order)
        "images" -> MakeRoute.Images
        // the newest project on this phone, as on iPhone; a new one when there is none
        "editor" -> EditorRoute.Editor(com.edity.app.editor.Editor.projects.maxByOrNull { it.changed }?.id)
        "hub" -> when (id) {
            "planner" -> link.getQueryParameter("item")?.let { HubRoute.PlannerItem(it) } ?: HubRoute.Planner()
            "videos" -> param("clip")?.let { HubRoute.VideoDetail(it, order) } ?: when {
                order != null -> HubRoute.OrderVideos(order)
                param("tab") == "links" -> HubRoute.ReviewLinks
                else -> HubRoute.Videos
            }
            "portfolio" -> HubRoute.Portfolio(param("video"))
            "channel" -> HubRoute.Channel
            "profile" -> HubRoute.HubProfile
            "services" -> when (val service = p.getOrNull(2)) {
                null -> HubRoute.Services
                "new" -> HubRoute.ServiceEdit()
                else -> if (service.validId()) HubRoute.ServiceEdit(service) else null
            }
            "deals" -> HubRoute.Deals
            "mediakit" -> HubRoute.HubMediaKit
            "finance" -> HubRoute.Finance
            "plan" -> HubRoute.HubPlan
            // the tab "ฉัน" is the Creator Hub, as on iPhone
            else -> AccountRoute.Me
        }
        "employer" -> when (id) {
            "find" -> EmployerRoute.Find
            "saved" -> EmployerRoute.Saved
            "jobs" -> if (p.getOrNull(2) == "new") MarketRoute.JobNew() else EmployerRoute.MyJobs
            "campaigns" -> p.getOrNull(2)?.let(EmployerRoute::Campaign)
                ?: param("id")?.let { if (link.getQueryParameter("edit") == "1") EmployerRoute.CampaignEdit(it) else EmployerRoute.Campaign(it) }
                ?: param("pack")?.let { EmployerRoute.CampaignNew(it) }
                ?: if (link.getQueryParameter("new") == "1") EmployerRoute.CampaignNew() else EmployerRoute.Campaigns
            "packs" -> EmployerRoute.Packs
            "orders" -> EmployerRoute.EmployerOrders
            "plan" -> EmployerRoute.EmployerPlan
            "profile" -> EmployerRoute.EmployerProfile
            else -> EmployerRoute.EmployerHome
        }
        "account" -> when {
            id == "settings" -> if (p.getOrNull(2) == "blocked") AccountRoute.Blocked else AccountRoute.Settings
            link.fragment == "orders" -> MarketRoute.Chats
            link.fragment == "memory" -> AccountRoute.Memory
            link.fragment == "templates" -> AccountRoute.MyTemplates
            else -> AccountRoute.Credits
        }
        "auth" -> if (id == "sign-up") StartRoute.SignUp() else if (id == "sign-in") StartRoute.SignIn() else null
        "gallery" -> GalleryRoute.takeIf { BuildConfig.DEBUG }
        "terms" -> AccountRoute.Terms
        "privacy" -> AccountRoute.Privacy
        else -> null
    }
}

/** the tab a link from outside opens in */
internal fun placeOf(route: Route): Tab = when (route) {
    is MarketRoute.OrderRoom -> Tab.Chat
    is MarketRoute -> Tab.Work
    is HubRoute, is EmployerRoute, is AccountRoute -> Tab.Me
    else -> Tab.Home
}
