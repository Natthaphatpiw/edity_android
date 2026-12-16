package com.edity.app.editor.timeline

import com.edity.app.core.generated.Clip
import com.edity.app.core.generated.Labels
import com.edity.app.core.generated.Project
import com.edity.app.design.DuoIcon
import com.edity.app.editor.engine.asset
import com.edity.app.editor.engine.isAudio
import com.edity.app.editor.engine.isCaption
import com.edity.app.editor.engine.isEffect
import com.edity.app.editor.engine.isImage
import com.edity.app.editor.engine.isSticker
import com.edity.app.editor.engine.isText
import com.edity.app.editor.engine.isVideo
import com.edity.app.editor.engine.rate
import java.math.RoundingMode

/** 4, 4.25, 0.5: at most [digits] decimals, none that are zero */
internal fun short(v: Double, digits: Int = 2): String = v.toBigDecimal().setScale(digits, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
internal fun seconds(v: Double) = "${short(v)} วิ"

/** what is written on the clip */
internal fun Clip.title(p: Project): String = when {
    isText -> text.orEmpty()
    isSticker -> emoji.orEmpty()
    isEffect -> Labels.effectLabels[effect] ?: effect.orEmpty()
    else -> (p.asset(assetId)?.name ?: name.orEmpty()) + if (rate != 1.0) " ${short(rate)}x" else ""
}

internal val Clip.duo get() = when {
    isVideo -> DuoIcon.Video
    isImage -> DuoIcon.Image
    isText -> if (isCaption) DuoIcon.Caption else DuoIcon.Text
    isAudio -> DuoIcon.Music
    isSticker -> DuoIcon.Sticker
    else -> DuoIcon.Effects
}
