package com.edity.app.market

import android.content.Context
import android.graphics.pdf.PdfDocument
import android.view.View
import android.view.ViewGroup
import android.widget.ScrollView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import com.edity.app.core.media.activity
import com.edity.app.core.net.ApiException
import com.edity.app.design.Palette
import com.edity.app.shared.shareFile
import java.io.File
import java.io.IOException
import kotlin.math.ceil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.android.awaitFrame
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * Draws [page] on one long sheet as wide as A4 and writes it as a PDF, in the app's own type. The page is put beside
 * the screen for a moment, because only what stands in a window is laid out. [wait] gives pictures time to arrive.
 */
internal suspend fun paperOf(context: Context, name: String, wait: Long = 0, page: @Composable () -> Unit): File = withContext(Dispatchers.Main) {
    val activity = context.activity
    val root = activity.findViewById<ViewGroup>(android.R.id.content)
    val normal = Density(2f, 1f)
    val width = with(normal) { PaperWidth.roundToPx() }
    val view = ComposeView(activity).apply {
        translationX = -2f * width - root.width
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        setContent { CompositionLocalProvider(LocalDensity provides normal) { Box(Modifier.width(PaperWidth).background(Palette.Card).padding(32.dp)) { page() } } }
    }
    // a scroller lets the page be taller than the screen
    val holder = ScrollView(activity).apply { addView(view, ViewGroup.LayoutParams(width, ViewGroup.LayoutParams.WRAP_CONTENT)) }
    root.addView(holder, ViewGroup.LayoutParams(width, ViewGroup.LayoutParams.MATCH_PARENT))
    try {
        repeat(3) { awaitFrame() }
        delay(wait)
        val pdf = PdfDocument()
        val scale = PaperWidth.value / width
        val sheet = pdf.startPage(PdfDocument.PageInfo.Builder(PaperWidth.value.toInt(), ceil(view.height * scale).toInt().coerceAtLeast(1), 1).create())
        sheet.canvas.scale(scale, scale)
        view.draw(sheet.canvas)
        pdf.finishPage(sheet)
        val file = shareFile(name)
        withContext(Dispatchers.IO) { file.outputStream().use(pdf::writeTo) }
        pdf.close()
        file
    } catch (_: IOException) {
        throw ApiException(400, "สร้างไฟล์ไม่สำเร็จ ลองอีกครั้ง")
    } finally {
        root.removeView(holder)
    }
}

/** A4 at 72 dots per inch */
private val PaperWidth = 595.dp
