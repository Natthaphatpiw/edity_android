package com.edity.app.shared

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.edity.app.core.net.ApiException
import com.edity.app.design.Toasts
import com.edity.app.employer.campaign.name
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Puts a finished clip or picture into the phone's gallery, in an album called Edity, and says so. Needs no permission.
 * Before Android 10 it would need one, so there the share sheet opens instead.
 */
suspend fun Context.keepInGallery(file: File, type: String) {
    if (Build.VERSION.SDK_INT < 29) return share(file, type)
    withContext(Dispatchers.IO) {
        val video = type.startsWith("video/")
        val place = if (video) MediaStore.Video.Media.EXTERNAL_CONTENT_URI else MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        val about = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, file.name)
            put(MediaStore.MediaColumns.MIME_TYPE, type)
            put(MediaStore.MediaColumns.RELATIVE_PATH, (if (video) Environment.DIRECTORY_MOVIES else Environment.DIRECTORY_PICTURES) + "/Edity")
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        var row: android.net.Uri? = null
        try {
            val uri = contentResolver.insert(place, about) ?: throw IOException("no row")
            row = uri
            (contentResolver.openOutputStream(uri) ?: throw IOException("no stream")).use { out -> file.inputStream().use { it.copyTo(out) } }
            contentResolver.update(uri, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null)
        } catch (_: IOException) {
            row?.let { contentResolver.delete(it, null, null) }
            throw ApiException(400, "บันทึกลงเครื่องไม่สำเร็จ ลองแชร์ไฟล์ไปเก็บที่อื่นแทน")
        }
    }
    Toasts.show("บันทึกลงแกลเลอรีแล้ว")
}
