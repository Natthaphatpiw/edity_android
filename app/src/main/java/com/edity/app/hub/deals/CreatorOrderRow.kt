package com.edity.app.hub.deals

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.baht
import com.edity.app.core.generated.Labels
import com.edity.app.core.generated.Order
import com.edity.app.core.generated.OrderStatuss
import com.edity.app.core.upload.text
import com.edity.app.design.NumberText
import com.edity.app.design.Palette
import com.edity.app.design.Tag
import com.edity.app.design.TagTone
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.design.pressRow
import com.edity.app.design.semibold
import com.edity.app.hub.planner.mine
import com.edity.app.hub.planner.open
import com.edity.app.market.Fees
import com.edity.app.market.order.creatorNext
import com.edity.app.nav.LocalNav
import com.edity.app.nav.MarketRoute

/** what the creator receives in all */
val Order.creatorNet get() = price - creatorFee + if (editableHandoff == true) Fees.now.editableHandoffCreatorThb else 0.0

@Composable
fun CreatorOrderRow(o: Order) {
    val nav = LocalNav.current
    val next = o.creatorNext
    Row(Modifier.fillMaxWidth().pressRow { nav.open(MarketRoute.OrderRoom(o.id)) }.padding(vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(o.title, style = Type.Base.medium)
            Text(o.buyerName, style = Type.Sm, color = Palette.Ink2)
            Text(next.text, style = if (next.mine) Type.Sm.medium else Type.Sm, color = if (next.mine) Palette.Ink else Palette.Ink2)
            Tag(Labels.orderStatus[o.status].orEmpty(), tone = if (next.mine) TagTone.Sky else if (o.status == OrderStatuss.COMPLETED) TagTone.Good else TagTone.Plain)
        }
        Column(horizontalAlignment = Alignment.End) {
            NumberText(baht(o.creatorNet), style = Type.Lg.semibold)
            Text("คุณได้รับ", style = Type.Sm, color = Palette.Ink2)
        }
    }
}
