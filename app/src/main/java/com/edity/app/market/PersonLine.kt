package com.edity.app.market

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.edity.app.design.SampleTag
import com.edity.app.design.Tag
import com.edity.app.design.Type
import com.edity.app.design.VerifiedName
import com.edity.app.design.medium

/** A name with what is known about it: checked by Edity, a sample, someone who paid to be shown first */
@Composable
internal fun PersonName(name: String, verified: Boolean, demo: Boolean, modifier: Modifier = Modifier, promoted: Boolean = false, style: TextStyle = Type.Base.medium) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        VerifiedName(name, verified, Modifier.weight(1f, fill = false), style)
        if (demo) SampleTag() else if (promoted) Tag("โปรโมต")
    }
}
