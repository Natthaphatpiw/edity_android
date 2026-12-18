package com.edity.app.editor.cloud

import com.edity.app.core.generated.MediaAsset
import com.edity.app.editor.engine.isImage
import kotlin.math.abs
import kotlin.math.roundToInt

/** May [b] take the place of [a]? Same kind, and the same length or size. Two devices measure one film a few hundredths of a second apart */
internal fun sameFile(a: MediaAsset, b: MediaAsset): Boolean = a.kind == b.kind && when {
    a.isImage -> a.width == null || a.width == b.width && a.height == b.height
    else -> a.duration <= 0 || abs(a.duration - b.duration) < 0.5
}

internal fun whatWasUsed(a: MediaAsset): String = if (a.isImage) "${a.width?.toInt() ?: 0} x ${a.height?.toInt() ?: 0} พิกเซล" else "ยาว ${a.duration.roundToInt()} วินาที"
