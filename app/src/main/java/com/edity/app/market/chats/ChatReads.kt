package com.edity.app.market.chats

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.setValue
import com.edity.app.core.generated.Order
import com.edity.app.core.store.Store
import com.edity.app.core.upload.text
import com.edity.app.design.kept
import java.time.Instant

/** Until when each conversation was read on this phone. The server keeps no such mark, so what came before the app was first opened counts as read */
object ChatReads {
    /** a list of orders carries only this many of the newest messages of each */
    const val InList = 30
    private var from by Store.text("chat.from", "")
    private var kept by Store.json<Map<String, String>>("chat.reads")
    private val seen = mutableStateMapOf<String, String>()

    init {
        if (from.isEmpty()) from = Instant.now().toString()
        kept?.let(seen::putAll)
    }

    fun read(o: Order) {
        val last = o.messages.maxOfOrNull { it.at } ?: return
        if (last <= seen[o.id].orEmpty()) return
        seen[o.id] = last
        kept = seen.toMap()
    }

    /** messages of the other side that were not on screen yet */
    fun unread(o: Order, me: String): Int {
        val until = maxOf(seen[o.id].orEmpty(), from)
        return o.messages.count { it.from != me && it.from != "system" && it.at > until }
    }
}
