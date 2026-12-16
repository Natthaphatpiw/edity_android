package com.edity.app.editor.room

import com.edity.app.editor.engine.TimelineOps
import com.edity.app.editor.engine.clip
import com.edity.app.editor.engine.clipsOn
import com.edity.app.editor.engine.end
import com.edity.app.editor.engine.main
import com.edity.app.editor.engine.track

/** which part of a clip a finger holds */
internal enum class Pull { Move, Start, End }

/** [ids] hung on the finger, which lets go: everything is put in order as the website does when a drag ends */
internal fun EditorModel.letGo(ids: List<String>, pull: Pull, from: String) {
    live { p ->
        var n = p
        val main = p.main.id
        var touched = from == main
        for (id in ids) {
            val c = n.clip(id) ?: continue
            if (c.trackId == main) { touched = true; continue }
            // landed on another clip of a side row: a free row of the same kind
            if (!TimelineOps.isFree(n, c.trackId, c.start, c.end, except = id)) n.track(c.trackId)?.kind?.let { kind ->
                val (q, to) = TimelineOps.findTrack(n, kind, c.start, c.end, except = id)
                n = TimelineOps.change(q, id) { it.copy(trackId = to) }
            }
        }
        if (touched && magnet) n = TimelineOps.pack(n)
        // gaps stay, but clips of the main row still never overlap: later ones are pushed along
        else if (touched) for (id in ids) {
            val c = n.clip(id) ?: continue
            if (c.trackId != main || TimelineOps.isFree(n, main, c.start, c.end, except = id)) continue
            val others = n.clipsOn(main).filter { it.id != id }
            when (pull) {
                Pull.End -> others.firstOrNull { it.start >= c.start }?.let { n = TimelineOps.shift(n, main, it.start, c.end - it.start) }
                Pull.Start -> others.lastOrNull { it.start < c.start }?.let { n = TimelineOps.shift(n, main, c.start, it.end - c.start) }
                Pull.Move -> n = TimelineOps.insertOnMain(n.copy(clips = n.clips.filter { it.id != id }), c, c.start)
            }
        }
        n
    }
    endGesture()
}
