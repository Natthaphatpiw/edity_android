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
        "templates" -> when (id) { null -> MakeRoute.Templates(); "new" -> MakeRoute.TemplateNew; else -> MakeRoute.TemplateDetail(id) }
        "orders" -> id?.let(MarketRoute::OrderRoom)
        "deal" -> id?.let(MarketRoute::DealLink)
        "review" -> id?.let(MarketRoute::ReviewRoom)
        "m" -> id?.let(MarketRoute::MediaKit)
        "studio" -> MakeRoute.Studio()
        "images" -> MakeRoute.Images
        "editor" -> EditorRoute.Projects
        "hub" -> when (id) {
            "planner" -> link.getQueryParameter("item")?.let { HubRoute.PlannerItem(it) } ?: HubRoute.Planner()
            "videos" -> link.getQueryParameter("clip")?.takeIf { it.isNotBlank() }?.let(HubRoute::VideoDetail) ?: HubRoute.Videos
            "portfolio" -> HubRoute.Portfolio()
            "profile" -> HubRoute.HubProfile
            "services" -> HubRoute.Services
            "deals" -> HubRoute.Deals
            "mediakit" -> HubRoute.HubMediaKit
            "finance" -> HubRoute.Finance
            "plan" -> HubRoute.HubPlan
            else -> HubRoute.HubHome
        }
        "employer" -> when (id) {
            "find" -> EmployerRoute.Find
            "saved" -> EmployerRoute.Saved
            "jobs" -> EmployerRoute.MyJobs
            "campaigns" -> (p.getOrNull(2) ?: link.getQueryParameter("id"))?.let(EmployerRoute::Campaign) ?: link.getQueryParameter("pack")?.let { EmployerRoute.CampaignNew(it) }
                ?: if (link.getQueryParameter("new") == "1") EmployerRoute.CampaignNew() else EmployerRoute.Campaigns
            "packs" -> EmployerRoute.Packs
            "orders" -> EmployerRoute.EmployerOrders
            "plan" -> EmployerRoute.EmployerPlan
            "profile" -> EmployerRoute.EmployerProfile
            else -> EmployerRoute.EmployerHome
        }
        "account" -> when {
            id == "settings" -> AccountRoute.Settings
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
