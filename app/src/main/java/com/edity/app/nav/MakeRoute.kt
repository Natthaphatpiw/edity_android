package com.edity.app.nav

import kotlinx.serialization.Serializable

/** Group B: home and everything that makes clips, pictures and templates */
@Serializable
sealed interface MakeRoute : Route {
    /** tab หน้าแรก */
    @Serializable data object Home : MakeRoute
    /** เครื่องมือทั้งหมด */
    @Serializable data object Tools : MakeRoute

    /**
     * Tab น้อง Edity: what to cut and how. [reference] starts with "cut like this clip", [styleId] with a remembered style (its id or
     * its pack's), [plannerId] with the script of a planned clip, [orderId] with the brief of a hired job,
     * [note] with words typed already (a script that is not kept yet)
     */
    @Serializable data class Studio(val reference: Boolean = false, val styleId: String? = null, val plannerId: String? = null, val orderId: String? = null, val note: String? = null) : MakeRoute
    /** the clip being made: working, questions, what stopped it, the finished clip */
    @Serializable data object StudioCut : MakeRoute
    /** the styles Edity remembers */
    @Serializable data object MyStyles : MakeRoute, NeedsAccount
    @Serializable data class StylePack(val id: String) : MakeRoute
    /** puts one's own style up for others, or changes the one with [packId] */
    @Serializable data class StyleShare(val packId: String? = null) : MakeRoute, NeedsAccount

    /** สร้างภาพ */
    @Serializable data object Images : MakeRoute
    @Serializable data class Templates(val category: String? = null, val styles: Boolean = false) : MakeRoute
    @Serializable data class TemplateDetail(val id: String) : MakeRoute
    /** a template from one sentence; the AI asks for an account when it is needed */
    @Serializable data object TemplateNew : MakeRoute
    /** three openings for one clip, and the Lemon8 pictures from it */
    @Serializable data class Openings(val videoId: String) : MakeRoute, NeedsAccount
    @Serializable data class Lemon8(val videoId: String) : MakeRoute, NeedsAccount
}
