package com.edity.app.hub.profile

import com.edity.app.core.format.whole
import com.edity.app.core.generated.HubProfile
import com.edity.app.core.generated.Labels
import com.edity.app.core.generated.PlatformStat
import com.edity.app.core.generated.User
import com.edity.app.core.net.json
import com.edity.app.employer.campaign.name
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNull

/** the creator profile as its form holds it. A profile not started yet takes the name and picture of the account */
@Serializable
data class ProfileDraft(
    val name: String = "", val handle: String = "", val avatar: String = "", val tagline: String = "", val bio: String = "", val city: String = "",
    val categories: List<String> = emptyList(), val styles: List<String> = emptyList(), val platforms: List<PlatformStat> = emptyList(),
    val femalePct: String = "", val ages: List<String> = emptyList(), val audienceNote: String = "",
    val dealTypes: List<String> = emptyList(), val rateFrom: Double = 0.0, val availability: String = "open",
    val line: String = "", val phone: String = "", val email: String = "",
) {
    /** the same rule the server applies, so the list is right before saving */
    val missing get() = listOfNotNull("name".takeIf { name.trim().length < 2 }, "bio".takeIf { bio.trim().length < 40 }, "categories".takeIf { categories.isEmpty() }, "platforms".takeIf { platforms.isEmpty() })
    val niche get() = categories.joinToString(" และ ") { Labels.marketCategories[it].orEmpty() }
    val style get() = styles.joinToString(", ") { Labels.contentStyles[it].orEmpty() }

    fun body(publish: Boolean?) = json(
        "name" to name, "handle" to handle.ifEmpty { null }, "avatar" to avatar, "tagline" to tagline, "bio" to bio, "city" to city,
        "categories" to categories, "styles" to styles, "dealTypes" to dealTypes, "rateFrom" to rateFrom, "availability" to availability,
        "platforms" to platforms.map { p -> json("platform" to p.platform, "followers" to p.followers, "avgViews" to p.avgViews, "url" to p.url.orEmpty().trim().let { u -> if (u.isEmpty() || "://" in u) u else "https://$u" }) },
        "audience" to json("femalePct" to (femalePct.toDoubleOrNull() ?: JsonNull), "ages" to ages, "note" to audienceNote),
        "contact" to json("line" to line, "phone" to phone, "email" to email), "publish" to publish,
    )

    companion object {
        fun of(p: HubProfile, user: User?): ProfileDraft {
            val contact = p.contact
            val c = p.creator ?: return ProfileDraft(user?.name.orEmpty(), avatar = user?.image.orEmpty(), line = contact.line, phone = contact.phone, email = contact.email)
            return ProfileDraft(
                c.name, c.handle, c.avatar.orEmpty(), c.tagline, c.bio, c.city, c.categories, c.styles, c.platforms, c.audience.femalePct?.whole.orEmpty(), c.audience.ages.orEmpty(), c.audience.note.orEmpty(),
                c.dealTypes, c.rateFrom, c.availability.ifEmpty { "open" }, contact.line, contact.phone, contact.email,
            )
        }
    }
}
