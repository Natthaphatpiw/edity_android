package com.edity.app.core

import android.os.StatFs
import android.os.storage.StorageManager
import java.io.File
import java.io.IOException

/** Run on the file or export worker. Android can reclaim cache space for a large export. */
internal fun allocatableBytes(folder: File): Long {
    val storage = Core.context.getSystemService(StorageManager::class.java)
    return try {
        storage.getAllocatableBytes(storage.getUuidForPath(folder))
    } catch (_: IOException) {
        StatFs(folder.path).availableBytes
    }
}
