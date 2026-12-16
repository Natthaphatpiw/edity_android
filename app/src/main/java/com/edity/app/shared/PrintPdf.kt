package com.edity.app.shared

import android.content.Context
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import com.edity.app.core.media.activity
import com.edity.app.employer.campaign.name
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

/** the system's print page for a PDF made on this phone; from there it can also be kept as a file */
fun Context.printPdf(file: File) {
    val printer = this.activity.getSystemService(PrintManager::class.java)
    // the papers are laid out on A4
    printer.print(file.name, PdfPages(file), PrintAttributes.Builder().setMediaSize(PrintAttributes.MediaSize.ISO_A4).build())
}

private class PdfPages(private val file: File) : PrintDocumentAdapter() {
    override fun onLayout(old: PrintAttributes?, new: PrintAttributes?, cancel: CancellationSignal?, done: LayoutResultCallback, extras: Bundle?) {
        if (cancel?.isCanceled == true) return done.onLayoutCancelled()
        done.onLayoutFinished(PrintDocumentInfo.Builder(file.name).setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT).setPageCount(1).build(), old != new)
    }

    override fun onWrite(pages: Array<out PageRange>?, to: ParcelFileDescriptor, cancel: CancellationSignal?, done: WriteResultCallback) {
        try {
            file.inputStream().use { from -> FileOutputStream(to.fileDescriptor).use { from.copyTo(it) } }
            done.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
        } catch (e: IOException) {
            done.onWriteFailed(null)
        }
    }
}
