package com.edity.app

import android.net.Uri
import com.edity.app.core.generated.Project
import com.edity.app.editor.media.ProjectShelf
import com.edity.app.editor.media.MediaShelf
import com.edity.app.nav.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import java.util.UUID

class PhoneParityTest {
    private fun route(path: String) = routeOf(Uri.parse("edity://$path"))

    @Test fun explicitStudioModeAndOrder() {
        assertEquals(MakeRoute.Studio(reference = true), route("studio?mode=reference"))
        assertEquals(MakeRoute.Studio(orderId = "qa-1"), route("studio?order=qa-1"))
        assertNull(route("studio?order=%2Fother"))
    }

    @Test fun libraryRetainsOrderThroughDetails() {
        assertEquals(HubRoute.ReviewLinks, route("hub/videos?tab=links"))
        assertEquals(HubRoute.OrderVideos("qa"), route("hub/videos?order=qa"))
        assertEquals(HubRoute.VideoDetail("c", "qa"), route("hub/videos?order=qa&clip=c"))
        assertNull(route("hub/videos?order="))
    }

    @Test fun formsAndTabs() {
        assertEquals(MakeRoute.Templates(styles = true), route("templates?tab=styles"))
        assertEquals(HubRoute.ServiceEdit(), route("hub/services/new"))
        assertEquals(HubRoute.ServiceEdit("qa_missing"), route("hub/services/qa_missing"))
        assertEquals(MarketRoute.JobNew(), route("employer/jobs/new"))
        assertEquals(route("jobs/new"), route("employer/jobs/new"))
        assertEquals(MarketRoute.Chats, route("account#orders"))
        assertEquals(AccountRoute.Credits, route("account"))
        assertEquals(Tab.Chat, Tab.of(requireNotNull(route("account#orders"))))
    }

    /** with the cases of `SafetyTest`: an address needs a real phone to be read */
    @Test fun theAddressOfTheBlockedListOpensIt() {
        assertEquals(AccountRoute.Blocked, route("account/settings/blocked"))
        assertEquals(AccountRoute.Settings, route("account/settings/security"))
    }

    @Test fun sameScreensAsIPhone() {
        assertEquals(AccountRoute.Me, route("hub"))
        assertEquals(Tab.Me, Tab.of(requireNotNull(route("hub"))))
        assertEquals(HubRoute.Portfolio("v1"), route("hub/portfolio?video=v1"))
        assertEquals(HubRoute.Portfolio(), route("hub/portfolio"))
        assertEquals(EmployerRoute.CampaignEdit("c1"), route("employer/campaigns?id=c1&edit=1"))
        assertEquals(EmployerRoute.Campaign("c1"), route("employer/campaigns?id=c1"))
        assertEquals(EmployerRoute.Campaign("c2"), route("employer/campaigns/c2"))
        val newest = com.edity.app.editor.Editor.projects.maxByOrNull { it.changed }?.id
        assertEquals(EditorRoute.Editor(newest), route("editor"))
    }

    @Test fun anonymousAndTwoAccountsMayUseTheSameProjectAndMediaIds() = runBlocking(Dispatchers.Main) {
        val original = com.edity.app.core.session.Session.user?.id
        val a = UUID.randomUUID().toString()
        val b = UUID.randomUUID().toString()
        val id = "p_" + UUID.randomUUID().toString()
        val asset = "m_" + UUID.randomUUID().toString()
        try {
            ProjectShelf.select(a)
            val shelfA = ProjectShelf.current
            shelfA.write(Project(id = id, name = "ร่าง A"))
            MediaShelf.place(asset, "txt").writeText("A")
            ProjectShelf.select(null)
            assertNull(ProjectShelf.current.read(id))
            assertNull(MediaShelf.file(asset))
            ProjectShelf.select(b)
            val shelfB = ProjectShelf.current
            assertFalse(shelfB.cards.any { it.id == id })
            assertNull(shelfB.read(id))
            assertNull(MediaShelf.file(asset))
            shelfB.write(Project(id = id, name = "ร่าง B"))
            MediaShelf.place(asset, "txt").writeText("B")
            // A's delayed autosave must stay with A even after B has signed in.
            shelfA.write(Project(id = id, name = "A ล่าสุด"))
            assertEquals("ร่าง B", shelfB.read(id)?.name)
            assertEquals("B", MediaShelf.file(asset)?.readText())
            shelfB.delete(id)
            ProjectShelf.select(a)
            assertEquals("A ล่าสุด", ProjectShelf.current.read(id)?.name)
            assertEquals("A", MediaShelf.file(asset)?.readText())
            assertEquals("A ล่าสุด", ProjectShelf.current.cards.single { it.id == id }.name)
            assertNull(ProjectShelf.current.read("../index"))
        } finally {
            val app = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().targetContext
            for (owner in listOf(a,b)) {
                ProjectShelf.select(owner)
                java.io.File(app.filesDir, "drafts/" + ProjectShelf.current.key).deleteRecursively()
            }
            ProjectShelf.select(original)
        }
    }
}
