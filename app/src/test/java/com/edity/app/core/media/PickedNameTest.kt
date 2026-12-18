package com.edity.app.core.media

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PickedNameTest {
    // 15 December 2026, 12:00 UTC: the 15th in every time zone the app is used in
    private val noon = 1_797_336_000_000L

    @Test fun aNumberFromThePickerBecomesWhenItWasShot() {
        val clip = Picked.pickedName(noon, "video/mp4", "mp4")
        assertTrue(clip, clip.startsWith("คลิป 15 ธ.ค. "))
        assertTrue(clip, clip.endsWith(".mp4"))
        assertTrue(Picked.pickedName(noon, "image/jpeg", "jpg").startsWith("รูป 15 ธ.ค. "))
        assertEquals(false, Picked.pickedName(noon, "video/mp4", "").contains('.') && Picked.pickedName(noon, "video/mp4", "").endsWith("."))
    }
}
