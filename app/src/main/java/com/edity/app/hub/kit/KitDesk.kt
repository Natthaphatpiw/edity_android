package com.edity.app.hub.kit

import android.net.Uri
import com.edity.app.core.generated.CreatorService
import com.edity.app.core.generated.HubProfile
import com.edity.app.core.generated.MediaKitConfig
import com.edity.app.core.generated.PublicMediaKit
import com.edity.app.core.generated.ServiceCard
import com.edity.app.core.net.Api
import com.edity.app.core.net.Paged
import com.edity.app.core.net.await
import com.edity.app.core.net.json
import com.edity.app.safety.removed
import kotlin.math.roundToLong
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

internal const val KitClipsMost = 6

/** what the designer reads: the profile, the page as it is now, and everything on sale. [kit] is missing until there is a profile */
class KitSource(val profile: HubProfile, val kit: PublicMediaKit? = null, val services: List<CreatorService> = emptyList())

suspend fun loadKit(): KitSource = coroutineScope {
    val profile = Api.get<HubProfile>("/v1/hub/profile")
    val creator = profile.creator ?: return@coroutineScope KitSource(profile)
    val services = async { Api.get<Paged<CreatorService>>("/v1/hub/services").items }
    KitSource(profile, Api.get<PublicMediaKit>("/v1/mediakit/${Uri.encode(creator.handle)}"), services.await())
}

/** pieces that can be put first */
val KitSource.clips get() = kit?.creator?.portfolio.orEmpty().filter { !it.id.isNullOrEmpty() }

/** the picked ones that still exist, in the order they were pressed */
fun KitSource.featured(c: MediaKitConfig) = c.featuredIds.filter { id -> clips.any { it.id == id } }

/** the page as it would come back from the server with the choices [c] */
fun KitSource.shown(c: MediaKitConfig): PublicMediaKit? {
    val k = kit ?: return null
    val cr = k.creator
    val typed = cr.platforms.filter { it.avgViews > 0 }
    val own = k.avgViewsFrom != "none"
    val avg = if (own) k.avgViewsComputed else if (typed.isEmpty()) 0.0 else typed.map { it.avgViews }.average().roundToLong().toDouble()
    val picked = c.featuredIds.mapNotNull { id -> cr.portfolio.firstOrNull { it.id == id } }
    return k.copy(
        creator = cr.copy(mediaKit = c),
        services = if (c.showRateCard) services.filter { it.status == "published" && !it.removed }.map { it.card } else emptyList(),
        avgViewsComputed = if (c.showStats) avg else 0.0,
        avgViewsFrom = if (!c.showStats || avg == 0.0) "none" else if (own) k.avgViewsFrom else "platforms",
        totalFollowers = if (c.showStats) cr.platforms.sumOf { it.followers } else 0.0,
        topClips = picked.ifEmpty { cr.portfolio.sortedByDescending { it.views }.take(KitClipsMost) },
    )
}

private val CreatorService.card get() = ServiceCard(
    startingPrice = packages.minOfOrNull { it.price } ?: 0.0, id = id, creatorId = creatorId, title = title, category = category, platforms = platforms, cover = cover, description = description,
    packages = packages, rating = rating, reviewCount = reviewCount, orders = orders, status = status,
)

/** every field in full: a switch that is off must reach the server */
fun MediaKitConfig.fields(featured: List<String>) = json(
    "theme" to theme, "accent" to accent, "layout" to layout, "headline" to headline, "showRateCard" to showRateCard, "showStats" to showStats, "showInquiry" to showInquiry, "featuredIds" to featured,
)
