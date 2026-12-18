package com.edity.app.core.upload

import kotlinx.serialization.json.JsonObject
import com.edity.app.core.net.json

/** What a file is for. It decides where the file goes and how big it may be (MOBILE_API 5.3) */
sealed class UploadFor(internal val fields: JsonObject, internal val folder: (me: String) -> String, internal val headers: Map<String, String> = emptyMap()) {
    /** a clip for the AI to watch; deleted after a day. 500 MB */
    data object Ai : UploadFor(json("kind" to "ai"), { "ai" })
    /** the creator's video library. The plan sets the size; 402 `plan`, 413 `storage` */
    data object Video : UploadFor(json("kind" to "video"), { "videos/$it" })
    /** a picture others may see. 5 MB: send what [com.edity.app.core.media.smallJpeg] gives */
    data object Image : UploadFor(json("kind" to "image"), { "images/$it" })
    /** the watermarked copy for a review room. 200 MB */
    data object Preview : UploadFor(json("kind" to "preview"), { "previews/$it" })
    /** a payment slip or a tax paper. 10 MB, opened through signed links only */
    data object Doc : UploadFor(json("kind" to "doc"), { "docs/$it" })
    /** A file of a project whose files are kept in the account. Counts in the plan's room like the library; 409 `account` once somebody else than [owner] is signed in */
    class Project(owner: String) : UploadFor(json("kind" to "project"), { "projects/$owner" }, mapOf("X-Edity-Account" to owner))
    /** a draft or a file of an order, for its two sides. 500 MB */
    class Order(id: String) : UploadFor(json("orderId" to id), { "orders/$id" })
}
