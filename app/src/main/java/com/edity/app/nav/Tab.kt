package com.edity.app.nav

import com.edity.app.design.DuoIcon

/** the five places of the bar. [icon] null is น้อง Edity's picture */
enum class Tab(val label: String, val icon: DuoIcon?, val root: Route) {
    Home("หน้าแรก", DuoIcon.Home, MakeRoute.Home),
    Work("งาน", DuoIcon.Briefcase, MarketRoute.Work()),
    Edity("น้อง Edity", null, MakeRoute.Studio()),
    Chat("แชท", DuoIcon.Chat, MarketRoute.Chats),
    Me("ฉัน", DuoIcon.User, AccountRoute.Me);

    companion object {
        /** the tab whose first screen this is, or null for a screen that is opened on top */
        fun of(route: Route) = entries.find { it.root::class == route::class }
    }
}
