package com.edity.app.make

import androidx.compose.ui.unit.dp
import com.edity.app.make.home.besideWidth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HomeDeskTest {
    @Test fun `the right side is as wide as a card on a phone`() {
        assertEquals(290.dp, besideWidth(705.dp, 290.dp))
        assertEquals(356.dp, besideWidth(1088.dp, 290.dp))
    }

    @Test fun `large text takes the two apart when there is no room`() {
        assertNull(besideWidth(705.dp, 435.dp))
        assertEquals(435.dp, besideWidth(1088.dp, 435.dp))
    }
}
