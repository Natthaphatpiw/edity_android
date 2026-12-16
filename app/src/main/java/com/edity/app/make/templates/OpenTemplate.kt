package com.edity.app.make.templates

import com.edity.app.core.generated.MediaAsset
import com.edity.app.core.generated.Project
import com.edity.app.core.generated.TemplateSpec
import com.edity.app.core.media.Picked
import com.edity.app.core.net.Api
import com.edity.app.core.net.ApiException
import com.edity.app.core.net.json
import com.edity.app.design.Toasts
import com.edity.app.editor.Editor
import com.edity.app.make.cut.at
import com.edity.app.make.cut.read
import com.edity.app.make.cut.wire
import kotlinx.serialization.json.JsonElement

/**
 * A template with the person's files in its slots, in order, kept as a project; the rest of the slots stay as cards to fill in the
 * editor. The project remembers the template: finishing it is what pays the person who made it. Returns the project's id.
 */
internal suspend fun openTemplate(spec: TemplateSpec, name: String, files: List<Picked>, templateId: String? = null): String {
    val made = Api.post<JsonElement>("/v1/edit/template", json("spec" to spec.wire(), "name" to name))
    var project = made.at("project").read<Project>() ?: throw ApiException(502, "เปิดเทมเพลตนี้ไม่ได้ ลองอีกครั้ง")
    project = Editor.adopt(project.copy(name = name, templateId = templateId ?: project.templateId))
    val taken = ArrayList<MediaAsset>()
    for ((i, file) in files.take(Editor.emptySlots(project).size).withIndex())
        try { taken += Editor.take(file) } catch (e: ApiException) { Toasts.show("ไฟล์ที่ ${i + 1}: ${e.message}") }
    if (taken.isNotEmpty()) {
        project = Editor.fillSlots(project, taken)
        Editor.save(project, Editor.picture(project))
    }
    return project.id
}
