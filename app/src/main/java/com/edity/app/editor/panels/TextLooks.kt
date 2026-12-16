package com.edity.app.editor.panels

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.edity.app.design.Corner
import com.edity.app.design.Palette
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.design.press
import com.edity.app.editor.EditorCatalog
import com.edity.app.editor.export.LookSamples
import com.edity.app.editor.room.EditorModel

/** Ready-made looks of text, each drawn the way it comes out in the video. [lit] adds a second word in the highlight's colour, for captions */
@Composable
internal fun TextLooks(model: EditorModel, looks: List<EditorCatalog.TextLook>, lit: Boolean = false, on: EditorCatalog.TextLook? = null, onPick: (EditorCatalog.TextLook) -> Unit) = PanelGrid(looks, 148.dp) { l, mod ->
    val art by produceState<ImageBitmap?>(null, l.id, lit) { value = LookSamples.text(l, lit)?.asImageBitmap() }
    Box(
        mod.height(60.dp).background(Palette.N700, Corner.field).then(if (l == on) Modifier.border(3.dp, Palette.Sky, Corner.field) else Modifier)
            .press(Corner.field, onInk = true) { model.buzz(); onPick(l) }.semantics { contentDescription = "${l.label} ${l.desc}" },
        contentAlignment = Alignment.Center,
    ) {
        // the plain name stands in until the sample is drawn
        art?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) } ?: Text(l.label, Modifier.padding(horizontal = 10.dp).clearAndSetSemantics { }, style = Type.Sm.medium, color = Color.White, maxLines = 1)
    }
}
