package com.edity.app.make.templates

import com.edity.app.core.format.whole
import com.edity.app.core.generated.ClipTemplate
import com.edity.app.core.net.Api
import com.edity.app.make.cut.at
import com.edity.app.make.cut.flag
import com.edity.app.make.cut.list
import com.edity.app.make.cut.read
import com.edity.app.make.cut.sellsHere
import com.edity.app.make.home.SameTake
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonElement

/** a template as the server lists it, with what this person did to it */
internal class ShelfTemplate(val template: ClipTemplate, val owned: Boolean, val saved: Boolean) {
    val locked get() = template.price > 0 && !owned
    val cost get() = (template.creditPrice ?: 12.0).whole
    fun with(owned: Boolean = this.owned, saved: Boolean = this.saved) = ShelfTemplate(template, owned, saved)
}

internal fun JsonElement?.shelfTemplate(): ShelfTemplate? = read<ClipTemplate>()?.let { ShelfTemplate(it, at("owned").flag == true, at("saved").flag == true) }

/** the whole list; every template carries all its slots, so it is read off the main thread */
internal suspend fun templateShelf(sort: String, category: String?, words: String): List<ShelfTemplate> {
    val all = Api.get<JsonElement>("/v1/templates", "sort" to sort, "category" to category, "q" to words.ifEmpty { null })
    return withContext(Dispatchers.Default) {
        // without sales, what would have to be bought is not shown
        val open = all.at("items").list.mapNotNull { it.shelfTemplate() }.filter { sellsHere || !it.locked }
        if (sort == "recommended") mixed(open) else open
    }
}

/** Edity's own first styles share one take: two or three others stand between them */
private fun mixed(all: List<ShelfTemplate>): List<ShelfTemplate> {
    val (same, rest) = all.partition { SameTake.containsMatchIn(it.template.cover) }
    if (same.isEmpty() || rest.isEmpty()) return all
    val out = ArrayList<ShelfTemplate>(all.size)
    var i = 0
    var j = 0
    while (i < same.size || j < rest.size) {
        if (i < same.size) out += same[i++]
        repeat(if (i % 2 == 0) 2 else 3) { if (j < rest.size) out += rest[j++] }
        if (i >= same.size) while (j < rest.size) out += rest[j++]
    }
    return out
}
