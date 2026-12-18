package com.edity.app.market.order

import com.edity.app.core.generated.Order
import com.edity.app.core.generated.OrderCounts
import com.edity.app.core.generated.OrderMessage
import com.edity.app.core.generated.OrdersPage
import com.edity.app.core.generated.PageInfo
import com.edity.app.core.net.Api
import com.edity.app.core.net.Paged
import com.edity.app.core.state.Ask
import com.edity.app.core.state.Rows

/** how many messages an order room opens with, and reads at a time going back */
internal const val ChatPage = 40

/** this person's orders, page by page; what comes along counts all of them */
internal suspend fun ordersPage(ask: Ask, vararg query: Pair<String, Any?>): Rows<Order, OrderCounts> =
    Api.get<OrdersPage>("/v1/market/orders", *query, *ask.query).let { Rows(it.items, it.total.toInt(), it.nextCursor, it.counts) }

/** the messages on screen, oldest first; [older] leads to the ones before them, null when they start at the first one */
internal data class Chat(val messages: List<OrderMessage>, val older: String?, val total: Double) {
    /** one page further back */
    fun withOlder(page: Paged<OrderMessage>): Chat {
        val have = messages.mapTo(HashSet()) { it.id }
        return Chat(page.items.filter { it.id !in have } + messages, page.nextCursor, page.total)
    }

    companion object {
        /** the room answered again with its [newest] messages: what was read further back in the [old] chat stays above them */
        fun of(old: Chat?, newest: List<OrderMessage>, page: PageInfo?): Chat {
            // a server from before pages sends every message and no page
            val now = Chat(newest, page?.nextCursor, page?.total ?: newest.size.toDouble())
            val first = newest.firstOrNull()?.id ?: return now
            // so many new ones that they do not reach the old ones: start again, or there would be a hole
            val at = old?.messages?.indexOfFirst { it.id == first } ?: -1
            return if (old == null || at < 1) now else now.copy(messages = old.messages.take(at) + newest, older = old.older)
        }
    }
}
