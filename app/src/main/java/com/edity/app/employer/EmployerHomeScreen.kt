package com.edity.app.employer

import androidx.compose.runtime.Composable
import com.edity.app.core.generated.EmployerProfile
import com.edity.app.core.net.Api
import com.edity.app.core.session.Session
import com.edity.app.core.state.resource
import com.edity.app.design.EdityCard
import com.edity.app.design.Page
import com.edity.app.design.SkeletonRows
import com.edity.app.design.loaded
import com.edity.app.employer.home.EmployerDesk
import com.edity.app.employer.home.EmployerIntro
import com.edity.app.employer.home.EmployerStart
import kotlinx.serialization.Serializable

@Serializable
data class MyEmployer(val employer: EmployerProfile? = null)

@Composable
fun myEmployer() = resource("my employer", on = "employer") { Api.get<MyEmployer>("/v1/employer/profile") }

/** The employer's side of Edity. Someone new says who is hiring; after that the screen starts with what waits for them */
@Composable
fun EmployerHomeScreen() {
    if (!Session.signedIn) return EmployerIntro()
    val mine = myEmployer()
    val d = mine.data
    when {
        d?.employer != null -> EmployerDesk(d.employer)
        d != null -> EmployerStart { mine.data = MyEmployer(it) }
        else -> Page("สำหรับนายจ้าง", onRefresh = { mine.refresh() }) { loaded(mine, { EdityCard { SkeletonRows(4) } }) { } }
    }
}
