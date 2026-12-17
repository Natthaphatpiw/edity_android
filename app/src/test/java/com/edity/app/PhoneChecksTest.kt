package com.edity.app

import com.edity.app.core.generated.Clip
import com.edity.app.core.generated.Project
import com.edity.app.core.generated.TimelineTrack
import com.edity.app.core.net.AppJson
import com.edity.app.core.push.RemoteAlerts
import com.edity.app.shared.ClipLibrary
import kotlinx.serialization.json.decodeFromJsonElement
import org.junit.Assert.*
import org.junit.Test

class PhoneChecksTest {
    @Test fun onlyKnownPushDestinations() {
        listOf("/orders/ord_1", "/account", "/hub/deals", "/hub/videos", "/studio", "/employer/campaigns", "/employer/packs").forEach { assertTrue(RemoteAlerts.validPath(it)) }
        listOf("/orders/", "/orders/../admin", "/orders/a?token=x", "/admin", "//example.org").forEach { assertFalse(RemoteAlerts.validPath(it)) }
        assertEquals(6, RemoteAlerts.topics.size)
    }

    @Test fun largeTimelineRoundTrip() {
        val p = Project(id = "roundtrip", name = "คลิป", fps = 30.0,
            tracks = listOf(TimelineTrack(id = "v"), TimelineTrack(id = "t")),
            clips = listOf(Clip(type = "video", id = "v1", trackId = "v", start = 0.0, duration = 2.0),
                Clip(type = "text", id = "caption", trackId = "t", start = 0.5, duration = 1.0, text = "ก".repeat(400_000))))
        val archive = requireNotNull(ClipLibrary.snapshot(p))
        val restored = AppJson.decodeFromJsonElement<Project>(archive)
        assertTrue(restored == p)
        assertNull(ClipLibrary.snapshot(p.copy(name = "ก".repeat(1_200_000))))
    }
}
