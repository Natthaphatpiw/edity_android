package com.edity.app.market.review

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.edity.app.core.Waiting
import com.edity.app.core.generated.ReviewComment
import com.edity.app.core.generated.ReviewLink
import com.edity.app.core.generated.ReviewRoomData
import com.edity.app.core.net.Api
import com.edity.app.core.net.ApiException
import com.edity.app.core.net.json
import com.edity.app.core.session.Session
import com.edity.app.core.state.Action
import com.edity.app.core.state.Changes
import com.edity.app.core.state.Resource
import com.edity.app.core.store.Store
import com.edity.app.core.upload.text
import com.edity.app.design.Toasts
import com.edity.app.market.order.path
import com.edity.app.market.order.post
import kotlin.math.round
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

private var keptName by Store.text("review.name", "")

/** The review room at work: the clip, who is looking, the comments. What a viewer may see is decided by the server */
@Stable
internal class ReviewDesk(val token: String, private val scope: CoroutineScope) {
    private val path = "/v1/reviews/$token"
    val room = Resource(scope) { read() }
    val data get() = room.data
    val review get() = data?.review
    /** the address that plays. A signed one is new in every answer: it changes only with the clip */
    var stream by mutableStateOf<String?>(null)
        private set
    private var playing = ""
    /** who comments, when nobody is signed in */
    var name by mutableStateOf(keptName)
    val unlocking = Action(scope)
    val sending = Action(scope)
    val verdict = Action(scope)
    val release = Action(scope)

    private suspend fun read(): ReviewRoomData = Api.get<ReviewRoomData>(path, headers = pass()).also(::clipOf)

    private fun pass() = passes[token]?.let { mapOf("X-Review-Pass" to it) } ?: emptyMap()

    private fun clipOf(r: ReviewRoomData) {
        val what = r.review?.let { "${it.round} ${it.released} ${r.role}" }.orEmpty()
        if (r.streamUrl == null || what != playing) stream = r.streamUrl
        playing = what
    }

    private fun take(r: ReviewRoomData) {
        clipOf(r)
        room.data = r
    }

    /** the address runs out after a while: asks for a new one */
    fun reloadClip() { playing = ""; room.reload() }

    /** the other side may be commenting right now */
    suspend fun watch() {
        while (true) {
            delay(20_000)
            if (review != null) try { take(read()) } catch (_: ApiException) { }
        }
    }

    @Serializable private class Unlocked(val room: ReviewRoomData = ReviewRoomData(), val pass: String? = null)
    @Serializable private class Pinned(val comment: ReviewComment = ReviewComment())
    @Serializable private class Released(val review: ReviewLink = ReviewLink())

    fun unlock(password: String) = unlocking.run {
        val r = Api.post<Unlocked>("$path/unlock", json("password" to password))
        r.pass?.let { passes[token] = it }
        take(r.room)
    }

    // ---- comments

    val current get() = data?.comments.orEmpty().filter { it.round == review?.round }.sortedBy { it.timeSec }
    val earlier get() = data?.comments.orEmpty().filter { it.round < (review?.round ?: 0.0) }
    /** what the client asked for in this round and nobody ticked off */
    val todo get() = current.filter { it.authorRole == "client" && !it.resolved }
    val canWrite get() = review?.released == false && data?.order?.status !in listOf("completed", "refunded", "cancelled")

    fun pin(text: String, at: Double, tag: String, onDone: () -> Unit) = sending.run {
        if (!Session.signedIn) keptName = name.trim()
        put(Api.post<Pinned>("$path/comments", json("timeSec" to at, "authorName" to name.trim(), "tag" to tag, "text" to text), headers = pass()).comment)
        onDone()
    }

    fun tick(c: ReviewComment) {
        put(c.copy(resolved = !c.resolved))
        scope.launch {
            try {
                Api.patch<Unit>("$path/comments/${c.id}", json("resolved" to !c.resolved))
            } catch (e: ApiException) {
                put(c)
                Toasts.show(e.message)
            }
        }
    }

    private fun put(c: ReviewComment) {
        val r = data ?: return
        room.data = r.copy(comments = if (r.comments.any { it.id == c.id }) r.comments.map { if (it.id == c.id) c else it } else r.comments + c)
    }

    // ---- what is decided about the clip

    fun approve(onDone: () -> Unit) = verdict.run {
        if (!Session.signedIn) keptName = name.trim()
        judged(Api.post("$path/approve", json("name" to if (Session.signedIn) "" else name.trim()), headers = pass()))
        onDone()
    }

    fun askChanges(note: String, onDone: () -> Unit) = verdict.run {
        judged(Api.post("$path/changes", json("note" to note), headers = pass()))
        onDone()
    }

    private suspend fun judged(r: ReviewRoomData) {
        take(r)
        Changes.tell("orders", "reviews")
        Waiting.refresh(now = true)
    }

    fun release(on: Boolean, onDone: () -> Unit = {}) = release.run {
        val id = review?.id ?: return@run
        val r = Api.post<Released>("/v1/reviews/$id/release", json("released" to on))
        data?.let { room.data = it.copy(review = it.review?.copy(released = r.review.released)) }
        Changes.tell("reviews")
        onDone()
    }

    private companion object {
        /** what a password opened, until the app is closed */
        val passes = HashMap<String, String>()
    }
}
