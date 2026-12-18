package com.edity.app.editor.room

import androidx.compose.runtime.Composable
import com.edity.app.editor.chat.ChatPanel
import com.edity.app.editor.chat.EditorChat
import com.edity.app.editor.clip.ClipPanel
import com.edity.app.editor.panels.BackdropPanel
import com.edity.app.editor.panels.CaptionPanel
import com.edity.app.editor.panels.EffectPanel
import com.edity.app.editor.panels.FilterPanel
import com.edity.app.editor.panels.MediaPanel
import com.edity.app.editor.panels.PictureMaker
import com.edity.app.editor.panels.PicturePanel
import com.edity.app.editor.panels.ProjectPanel
import com.edity.app.editor.panels.SizePanel
import com.edity.app.editor.panels.SoundPanel
import com.edity.app.editor.panels.StickerPanel
import com.edity.app.editor.panels.TextPanel
import com.edity.app.editor.panels.TransitionPanel

/** The tool in the timeline's place */
@Composable
internal fun EditorTool(model: EditorModel, chat: EditorChat, maker: PictureMaker) = when (model.panel) {
    EditorPanel.Timeline -> {}
    EditorPanel.Media -> MediaPanel(model, layer = false)
    EditorPanel.Overlay -> MediaPanel(model, layer = true)
    EditorPanel.Text -> TextPanel(model)
    EditorPanel.Captions -> CaptionPanel(model)
    EditorPanel.Sound -> SoundPanel(model)
    EditorPanel.Filters -> FilterPanel(model)
    EditorPanel.Size -> SizePanel(model)
    EditorPanel.Stickers -> StickerPanel(model)
    EditorPanel.Effects -> EffectPanel(model)
    EditorPanel.Transitions -> TransitionPanel(model)
    EditorPanel.Backdrop -> BackdropPanel(model)
    EditorPanel.Pictures -> PicturePanel(model, maker)
    EditorPanel.Clip -> ClipPanel(model)
    EditorPanel.Project -> ProjectPanel(model)
    EditorPanel.Chat -> ChatPanel(model, chat)
}
