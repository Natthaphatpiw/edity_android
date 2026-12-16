package com.edity.app.editor.stage

import androidx.compose.foundation.AndroidEmbeddedExternalSurface
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import com.edity.app.design.Corner
import com.edity.app.design.Duo
import com.edity.app.design.DuoIcon
import com.edity.app.design.Palette
import com.edity.app.design.Spinner
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.design.press
import com.edity.app.design.raised
import com.edity.app.design.semibold
import com.edity.app.design.tabular
import com.edity.app.editor.engine.frameOf
import com.edity.app.editor.play.PreviewEngine
import com.edity.app.editor.room.EditorModel
import com.edity.app.editor.room.EditorPanel
import kotlinx.coroutines.delay

/** The picture with everything that lies over it */
@Composable
internal fun Stage(model: EditorModel, stage: StageState, full: Boolean, modifier: Modifier = Modifier) {
    val empty = model.project.clips.isEmpty()
    Box(modifier.clipToBounds().onSizeChanged { stage.area = it.toSize() }, contentAlignment = Alignment.Center) {
        if (empty) StageEmpty(model) else {
            StagePicture(model, stage, full)
            if (!full) StageLines(model, stage, Modifier.fillMaxSize())
            Box(Modifier.fillMaxSize().stageTouch(model, stage).semantics { contentDescription = "ภาพตัวอย่างคลิป" })
        }
        if (model.picking) Text("แตะบนภาพตรงสีที่จะลบ", Modifier.align(Alignment.TopCenter).padding(top = 8.dp).background(Palette.Ink, Corner.pill).padding(horizontal = 16.dp, vertical = 8.dp), style = Type.Sm.medium, color = Color.White)
        if (!stage.fits) Text(
            stage.label,
            Modifier.align(Alignment.TopEnd).padding(6.dp).raised(Corner.pill).press(Corner.pill) { stage.fit() }.heightIn(min = 48.dp).padding(horizontal = 16.dp, vertical = 13.dp)
                .semantics { contentDescription = "ซูมภาพอยู่ ${stage.label} กดเพื่อกลับไปพอดีจอ" },
            style = Type.Sm.medium.tabular,
        )
        Waiting(stage)
    }
}

/** only when it takes long enough to be noticed */
@Composable
private fun Waiting(stage: StageState) {
    var long by remember { mutableStateOf(false) }
    LaunchedEffect(stage.waiting) { long = false; if (stage.waiting) { delay(500); long = true } }
    if (long) Spinner(color = Color.White, modifier = Modifier.background(Palette.Ink.copy(alpha = 0.6f), Corner.pill).padding(10.dp))
}

@Composable
private fun StagePicture(model: EditorModel, stage: StageState, full: Boolean) {
    val corner = with(LocalDensity.current) { 20.dp.toPx() }
    LaunchedEffect(model, full) {
        model.engine.onBoxes = { stage.boxes = it }
        model.engine.onWaiting = { stage.waiting = it }
        snapshotFlow { stage.frame(model.project.aspectRatio) to stage.fits }.collect { (f, fits) ->
            if (f.width > 2) model.engine.show(PreviewEngine.Place(f.left, f.top, f.width, f.height, if (fits && !full) corner else 0f))
        }
    }
    // a view of its own layer could not lie over the sky with round corners
    AndroidEmbeddedExternalSurface(Modifier.fillMaxSize(), isOpaque = false) {
        onSurface { surface, w, h ->
            model.engine.attach(surface, w, h)
            surface.onChanged { nw, nh -> model.engine.resize(nw, nh) }
            surface.onDestroyed { model.engine.detach() }
        }
    }
}

/** Before the first clip: where the picture will be, and the way to bring one */
@Composable
private fun StageEmpty(model: EditorModel) {
    val (w, h) = frameOf(model.project.aspectRatio)
    Box(Modifier.aspectRatio(w.toFloat() / h).background(Color.White.copy(alpha = 0.8f), Corner.inner).press(Corner.inner) { model.panel = EditorPanel.Media }, contentAlignment = Alignment.Center) {
        Column(Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Duo(DuoIcon.Upload, size = 32.dp)
            Text("เพิ่มคลิป", style = Type.Lg.semibold)
            Text("วิดีโอ เสียง หรือรูป แนะนำแนวตั้ง 9:16 ไฟล์อยู่ในเครื่องคุณ", style = Type.Sm, color = Palette.Ink2, align = TextAlign.Center)
        }
    }
}
