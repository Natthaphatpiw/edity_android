package com.edity.app.editor.engine

import com.edity.app.core.generated.Clip
import com.edity.app.core.generated.ClipTransition
import com.edity.app.core.generated.KeyEases
import com.edity.app.core.generated.MediaAsset
import com.edity.app.core.generated.PropKey
import com.edity.app.core.generated.TimelineTrack
import com.edity.app.core.generated.TransitionTypes
import com.edity.app.core.net.AppJson
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import kotlin.math.abs

/**
 * The project format of 2026-12-19: graphs between keys, transitions that mix two clips, sound taken out of a video.
 * The numbers are in [FormatValues], worked out from docs/EDITOR_FORMAT.md 2.4, 2.6 and 4.3.
 */
class FormatTest {
    private fun far(a: Double, b: Double, by: Double = 6e-5) = !(abs(a - b) <= by)

    // ---- graphs

    @Test fun everyGraphFollowsTheDocument() {
        val wrong = ArrayList<String>()
        val lines = FormatValues.graphs.lines()
        for (line in lines) {
            if (line.startsWith("custom")) {
                val curve = line.substringAfter('[').substringBefore(']').split(',').map { it.trim().toDouble() }
                val want = line.substringAfter(']').trim().split(' ').map { it.toDouble() }
                listOf(0.1, 0.25, 0.5, 0.75, 0.9).zip(want).forEach { (p, v) -> if (far(Ease.of("custom", p, curve), v)) wrong += "$curve at $p: ${Ease.of("custom", p, curve)} not $v" }
                continue
            }
            val words = line.split(' ')
            listOf(0.0, 0.1, 0.25, 0.5, 0.75, 0.9, 1.0).zip(words.drop(1).map { it.toDouble() }).forEach { (p, v) -> if (far(Ease.of(words[0], p), v)) wrong += "${words[0]} at $p: ${Ease.of(words[0], p)} not $v" }
        }
        assertEquals(emptyList<String>(), wrong)
        assertEquals(21, lines.size)
        assertEquals(KeyEases.all.toSet() - "custom", lines.map { it.substringBefore(' ') }.toSet() - "custom")
    }

    @Test fun whatCannotBeReadIsAStraightLine() {
        assertEquals(0.3, Ease.of("from-the-future", 0.3), 0.0)
        assertEquals(0.3, Ease.of(null, 0.3), 0.0)
        assertEquals(0.3, Ease.of("custom", 0.3, null), 0.0)
        assertEquals(0.3, Ease.of("custom", 0.3, listOf(0.3, 1.0)), 0.0)
        assertEquals(0.3, Ease.of("custom", 0.3, listOf(0.3, Double.NaN, 0.6, 1.0)), 0.0)
        // x outside 0…1 is held inside when the curve is followed, and when it is stored
        assertEquals(Ease.bezier(listOf(0.0, 0.0, 1.0, 1.0), 0.5), Ease.bezier(listOf(-3.0, 0.0, 4.0, 1.0), 0.5))
        assertEquals(listOf(0.0, -1.0, 1.0, 2.0), Ease.clean(listOf(-3.0, -4.0, 4.0, 3.14159)))
        assertEquals(listOf(0.123, 0.5, 0.5, 0.988), Ease.clean(listOf(0.12345, 0.5, 0.5, 0.98765)))
    }

    private fun picture(id: String, start: Double, length: Double, row: String = "") = Clip(type = "image", transform = PlainPlace, id = id, trackId = row, start = start, duration = length)

    @Test fun keysFollowTheirGraphAndStayInsideTheirLimits() {
        val own = listOf(PropKey(0.0, 1.0, "custom", listOf(0.3, -0.4, 0.6, 1.6)), PropKey(1.5, 1.4))
        assertEquals(1 + 0.4 * 0.1113, Keys.value(own, 0.375, 9.0), 6e-5)
        assertEquals(1 + 0.4 * 1.0722, Keys.value(own, 1.125, 9.0), 6e-5)
        // back-in dips below the start, back-out passes the end
        val c = picture("c", 0.0, 2.0).copy(keys = mapOf(
            "scale" to listOf(PropKey(0.0, 0.02, "back-in"), PropKey(1.0, 1.0)), "opacity" to listOf(PropKey(0.0, 0.0, "back-out"), PropKey(1.0, 1.0)), "x" to listOf(PropKey(0.0, 0.0, "back-out"), PropKey(1.0, 1.0)),
        ))
        val at = Keys.place(c, 0.5)
        assertEquals(0.01, at.scale, 0.0)
        assertEquals(1.0, at.opacity, 0.0)
        assertEquals(1.0877, at.x, 6e-5)
    }

    @Test fun editsKeepACurve() {
        val curve = listOf(0.3, -0.4, 0.6, 1.6)
        val base = TimelineOps.create()
        val c = picture("c", 0.0, 4.0, base.main.id).copy(keys = mapOf("x" to listOf(PropKey(0.0, 0.2, "custom", curve), PropKey(2.0, 0.8))))
        fun first(k: KeyLists?) = k?.get("x")?.get(0)?.curve
        assertEquals(curve, first(Keys.write(c, 0.0, mapOf("x" to 0.3)).keys))
        assertEquals(curve, first(Keys.move(c, 0.0, 0.5).keys))
        assertEquals(curve, first(Keys.shifted(c.keys, -0.5)))
        assertEquals(curve, first(Keys.scaled(c.keys, 2.0)))
        assertTrue(TimelineOps.split(base.copy(clips = listOf(c)), "c", 1.0).project.clips.all { first(it.keys) == curve })
        // another graph takes the curve away with it
        val plain = Keys.setEase(c, "x", 0.5, "bounce-out").keys!!["x"]!![0]
        assertEquals("bounce-out", plain.ease)
        assertNull(plain.curve)
        assertEquals(curve, first(Keys.setEase(c, "x", 0.5, "custom").keys))
        assertEquals("custom", Keys.easeAt(c, "x", 0.5))
    }

    // ---- the two layers of a cut

    private fun rest(name: String) = if (name == "alpha" || name == "scale") 1.0 else 0.0

    private fun words(s: CutMix.Step): Pair<String, Map<String, Double>> {
        fun of(p: CutMix.Place) = mapOf("alpha" to p.alpha.coerceIn(0.0, 1.0), "dx" to p.dx, "dy" to p.dy, "scale" to p.scale, "rot" to p.rot, "blur" to p.blur)
        return when (s) {
            is CutMix.Step.A -> "a" to of(s.place)
            is CutMix.Step.B -> "b" to of(s.place) + when (val o = s.only) {
                is CutMix.Reveal.Rect -> mapOf("x" to o.box.x, "y" to o.box.y, "w" to o.box.w, "h" to o.box.h)
                is CutMix.Reveal.Circle -> mapOf("cx" to o.x, "cy" to o.y, "r" to o.r)
                null -> emptyMap()
            }
            is CutMix.Step.Fill -> "fill" to mapOf("white" to (if (s.white) 1.0 else 0.0), "alpha" to s.alpha.coerceIn(0.0, 1.0))
        }
    }

    @Test fun cutsPlaceTheirLayersAsTheDocumentSays() {
        val wrong = ArrayList<String>()
        val lines = FormatValues.cuts.lines()
        for (line in lines) {
            val parts = line.split(" ; ")
            val head = parts[0].split(' ')
            val got = CutMix.steps(head[1], head[0].toDouble(), head[2] == "both", 1080.0, 1920.0, 540.0, 960.0).map(::words)
            val want = parts.drop(1).map { part -> part.substringBefore(' ') to (AppJson.parseToJsonElement(part.substringAfter(' ')) as JsonObject).mapValues { it.value.jsonPrimitive.content.toDouble() } }
            if (got.map { it.first } != want.map { it.first }) { wrong += "${parts[0]}: draws ${got.map { it.first }} not ${want.map { it.first }}"; continue }
            got.zip(want).forEach { (g, w) ->
                for (name in g.second.keys + w.second.keys) {
                    val a = g.second[name] ?: rest(name)
                    val b = w.second[name] ?: rest(name)
                    if (far(a, b)) wrong += "${parts[0]} ${g.first} $name: $a not $b"
                }
            }
        }
        assertEquals(emptyList<String>(), wrong)
        assertEquals(56, lines.size)
        // all twenty: the nineteen that mix, and the straight cut
        assertEquals(TransitionTypes.all.toSet(), CutMix.types + "none")
    }

    @Test fun cutsAreFoundWhereTwoPicturesMeet() {
        val base = TimelineOps.create()
        val m = base.main.id
        val a = picture("a", 0.0, 2.0004, m)
        val b = picture("b", 2.0, 3.0, m).copy(transition = ClipTransition("circle", 0.8))
        val d = picture("d", 6.0, 0.3, m).copy(transition = ClipTransition("fade", 0.8))
        val e = picture("e", 2.0, 2.0, "over").copy(transition = ClipTransition("fade", 0.5))
        val p = base.copy(clips = listOf(a, b, d, e))
        val cuts = Cuts(p)
        assertEquals("a", cuts.out["b"]?.id)
        // a gap before it, and another row: nothing goes out
        assertNull(cuts.out["d"])
        assertNull(cuts.out["e"])
        assertEquals(2.8, cuts.shownUntil(a), 6e-5)
        assertEquals(5.0, cuts.shownUntil(b), 0.0)
        assertEquals(0.3, Cuts.span(d), 0.0)
        assertEquals(0.25, Cuts.progress(b, 2.2)!!, 6e-5)
        assertNull(Cuts.progress(b, 2.81))
        assertNull(Cuts.progress(b, 1.9))
        // a type from a newer Edity is a straight cut
        assertNull(Cuts.progress(b.copy(transition = ClipTransition("page-curl", 0.8)), 2.2))
        // the timeline keeps its length
        assertEquals(6.3, p.length, 6e-5)
        // a video going out stays in the hands of its decoder until the transition is over
        val film = p.copy(clips = listOf(a.copy(type = "video"), b))
        assertEquals(setOf("a"), film.videosAt(2.5))
        assertEquals(emptySet<String>(), film.videosAt(2.9))
    }

    // ---- sound

    @Test fun aVoiceIsSpeechAndNeverGivesWayToItself() {
        val film = MediaAsset(id = "film", kind = "video", duration = 2.0, hasAudio = true)
        val base = TimelineOps.create().let { it.copy(assets = listOf(film), tracks = it.tracks + TimelineTrack("trk_a", "audio", "เสียง") + TimelineTrack("trk_b", "audio", "เสียง 2")) }
        // an audio clip whose file is a video: it sounds
        val music = TimelineOps.audioClip(film, 0.0, "music").copy(id = "music", trackId = "trk_a", duration = 2.0, duck = true)
        val voice = TimelineOps.audioClip(film, 1.0, "voice").copy(id = "voice", trackId = "trk_b", duration = 1.0, duck = true)
        val alone = SoundLevels(base.copy(clips = listOf(music)))
        assertEquals(listOf("film"), alone.voices.map { it.assetId })
        assertEquals(1.0, alone.level(alone.voices[0], 1.4), 1e-9)
        // a voice clip speaks from 1 s on: the music gives way to 0.32 of its level, and is untouched well before
        val both = SoundLevels(base.copy(clips = listOf(music, voice)))
        assertEquals(listOf(1.0..2.0), both.speech)
        assertEquals(0.32, both.level(both.voices[0], 1.4), 1e-9)
        assertEquals(1.0, both.level(both.voices[0], 0.4), 1e-9)
        // a voice never gives way to itself, whatever its switch says
        assertFalse(both.voices[1].ducks)
        assertEquals(1.0, both.level(both.voices[1], 1.5), 1e-9)
        // without the role nothing is speech here, and the music stays up
        val effect = SoundLevels(base.copy(clips = listOf(music, voice.copy(role = "sfx"))))
        assertEquals(1.0, effect.level(effect.voices[0], 1.4), 1e-9)
    }

    // ---- a project from the website

    /** the file as values, so that 30 and 30.0 are the same number */
    private fun plain(e: JsonElement): Any? = when (e) {
        is JsonObject -> e.mapValues { plain(it.value) }
        is JsonArray -> e.map(::plain)
        is JsonNull -> null
        is JsonPrimitive -> if (e.isString) e.content else e.content.toDoubleOrNull() ?: e.content
    }

    @Test fun aWebProjectOpensAndIsSavedUnchanged() {
        val raw = File("src/androidTest/assets/web-project.json").readText()
        val read = ProjectJson.read(raw)
        val p = read.project
        val b = p.clip("clp_b")!!
        assertEquals(ClipTransition("circle", 0.8), b.transition)
        assertEquals(PropKey(0.0, 1.0, "custom", listOf(0.3, -0.4, 0.6, 1.6)), b.keys!!["scale"]!![0])
        assertEquals("elastic-out", b.keys!!["x"]!![0].ease)
        assertEquals("voice", p.clip("clp_voice")!!.role)
        assertEquals("video", p.asset(p.clip("clp_voice")!!.assetId)!!.kind)

        // saved as the app saves it, nothing is lost and nothing is added
        val before = plain(AppJson.parseToJsonElement(raw))
        assertEquals(before, plain(AppJson.parseToJsonElement(ProjectJson.write(p, read.source))))
        // and again after an edit that touches the keyed clip
        val edited = TimelineOps.change(p, "clp_b") { Keys.write(it, 1.5, mapOf("scale" to 1.4)) }
        assertEquals(before, plain(AppJson.parseToJsonElement(ProjectJson.write(edited, read.source))))

        // its own curve moves the size: 1 + 0.4 * bezier(0.32)
        val size = Keys.place(b, 0.48).scale
        assertEquals(1 + 0.4 * Ease.bezier(listOf(0.3, -0.4, 0.6, 1.6), 0.48 / 1.5)!!, size, 1e-9)
        assertTrue(size > 1.05 && size < 1.2)
        assertEquals(0.6, Cuts.progress(b, 1.48)!!, 6e-5)
    }
}
