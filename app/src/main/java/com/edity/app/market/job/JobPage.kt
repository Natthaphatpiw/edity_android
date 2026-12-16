package com.edity.app.market.job

import com.edity.app.core.generated.EmployerPublic
import com.edity.app.core.generated.JobPost
import com.edity.app.core.generated.Proposal
import com.edity.app.core.session.Session
import kotlinx.serialization.Serializable

/** GET /v1/market/jobs/:id. The owner gets every offer, a creator only their own */
@Serializable
internal data class JobPage(val job: JobPost = JobPost(), val isOwner: Boolean = false, val proposals: List<Proposal> = emptyList(), val employer: EmployerPublic? = null) {
    /** the offer this person sent */
    val mine get() = if (isOwner) null else proposals.firstOrNull { it.creatorId == Session.user?.creatorId }
}
