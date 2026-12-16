package com.edity.app.make

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.edity.app.design.Heading
import com.edity.app.design.Page
import com.edity.app.design.Type
import com.edity.app.design.semibold
import com.edity.app.make.home.ToolGrid
import com.edity.app.make.home.Tools

/** Every place of Edity, one press away */
@Composable
fun ToolsScreen() = Page("เครื่องมือทั้งหมด", gap = 18.dp) {
    items(Tools.groups, key = { it.first }) { (name, tools) ->
        Column {
            Heading(name, Modifier.padding(horizontal = 8.dp), style = Type.Lg.semibold)
            ToolGrid(tools, Modifier.padding(top = 2.dp))
        }
    }
}
