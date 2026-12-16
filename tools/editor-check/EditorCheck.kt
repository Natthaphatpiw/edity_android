import com.edity.app.core.generated.*
import com.edity.app.editor.engine.*
import java.io.File
import kotlin.math.abs
import kotlin.system.exitProcess

// Checks the editor's maths against the values the website printed (etidy/docs/EDITOR_FORMAT.md, Appendix A). Run: tools/editor-check/run.sh

private var failed = 0
private var passed = 0
private fun same(what: String, got: Any?, want: Any?) {
    val ok = if (got is Double && want is Number) abs(got - want.toDouble()) < 0.0007 else got == want
    if (ok) passed++ else { failed++; println("WRONG $what: got $got, want $want") }
}
private fun near(what: String, got: List<Double>, vararg want: Double) {
    same("$what count", got.size, want.size)
    got.zip(want.toList()).forEachIndexed { i, (a, b) -> same("$what[$i]", a, b) }
}

private fun read(m: Moves) = mapOf(
    "alpha" to m.alpha, "rot" to m.rot, "dx" to m.dx, "dy" to m.dy, "scale" to m.scale, "scaleX" to m.scaleX, "scaleY" to m.scaleY, "blur" to m.blur, "wipe" to m.wipe, "split" to m.split, "flash" to m.flash,
    "dark" to m.dark, "reveal" to m.reveal, "letterPop" to m.letterPop, "wordPop" to m.wordPop, "wave" to m.wave, "extraTracking" to m.tracking, "glitch" to m.glitch,
)
private fun compare(what: String, m: Moves, json: String) {
    val want = Regex("\"(\\w+)\":(-?[\\d.]+)").findAll(json).associate { it.groupValues[1] to it.groupValues[2].toDouble() }
    val still = read(Moves())
    for ((k, v) in read(m)) same("$what $k", v, want[k] ?: still[k])
}

private fun appendix(path: String) {
    var part = ""
    var lines = 0
    for (l in File(path).readText().substringAfter("## Appendix A").substringBefore("**Keys, curve").lines()) {
        if (l == "transitions") part = "t"
        if (l.startsWith("motion lt")) part = "m"
        val row = Regex("^(?:(in|out) )?(?:([\\d.]+) )?([a-z-]+) (\\{.*})$").find(l) ?: continue
        val (way, p, type, json) = row.destructured
        val c = Clip(type = "text", duration = 10.0)
        val at = p.toDoubleOrNull() ?: 0.0
        lines++
        when {
            way == "in" -> compare(l.take(22), Moves.of(c.copy(animationIn = ClipAnimation(type, 1.0)), at, 1080.0, 1920.0), json)
            way == "out" -> compare(l.take(22), Moves.of(c.copy(animationOut = ClipAnimation(type, 1.0)), 10 - at, 1080.0, 1920.0), json)
            part == "t" -> compare("transition $type $p", Moves.of(c.copy(transition = ClipTransition(type, 1.0)), at, 1080.0, 1920.0), json)
            part == "m" -> {
                val (a, s) = mapOf("float" to (.35 to .55), "sway" to (.35 to .6), "pulse" to (.3 to 1.1), "heartbeat" to (.35 to 1.0), "wiggle" to (.4 to 2.2), "jitter" to (.35 to 6.0), "spin" to (.3 to .12)).getValue(type)
                compare("motion $type", Moves.of(c.copy(motion = LoopMotion(type, a, s)), 1.3, 1080.0, 1920.0), json)
            }
        }
    }
    check(lines > 120) { "appendix not read: $lines" }
}

private fun timeline() {
    val file = MediaAsset(id = "a", kind = "video", duration = 10.0, hasAudio = true)
    var p = TimelineOps.create()
    val main = p.main.id
    val a = Clip(type = "video", id = "A", trackId = main, start = 0.0, duration = 4.0, assetId = "a", trimStart = 2.0, speed = 1.5, fadeIn = .5, fadeOut = .5, transition = ClipTransition("fade", .4), animationIn = ClipAnimation("pop", .3),
        animationOut = ClipAnimation("fade", .3), zoom = listOf(ZoomKey(0.0, 1.0, .5, .5), ZoomKey(3.0, 1.2, .5, .5)), keys = mapOf("x" to listOf(PropKey(0.0, .4), PropKey(2.0, .6))))
    val b = Clip(type = "video", id = "B", trackId = main, start = 4.0, duration = 2.0, assetId = "a", trimStart = 0.0, speed = 1.0)
    p = p.copy(assets = listOf(file), clips = listOf(a, b))
    fun x(c: Clip?) = c!!.keys!!.getValue("x").map { it.t }
    fun z(c: Clip?) = c!!.zoom!!.map { it.t }

    val cut = TimelineOps.split(p, "A", 1.0)
    val l = cut.project.clip("A")!!
    val r = cut.project.clip(cut.right)!!
    same("split left", l.duration, 1.0); same("left fadeOut", l.fadeOut, 0.0); near("left zoom", z(l), 0.0); near("left x", x(l), 0.0, 2.0)
    same("left keeps transition", l.transition?.type, "fade"); same("left keeps in", l.animationIn?.type, "pop"); same("left out", l.animationOut, null)
    same("right start", r.start, 1.0); same("right duration", r.duration, 3.0); same("right trim", r.trimStart!!, 3.5); same("right fadeIn", r.fadeIn, 0.0); same("right fadeOut", r.fadeOut, 0.5)
    same("right out", r.animationOut?.type, "fade"); near("right zoom", z(r), 2.0); near("right x", x(r), -1.0, 1.0); same("right transition", r.transition, null)
    // every moment shows the same source picture and the same place as before the cut
    for (t in listOf(0.0, .5, .999, 1.0, 1.7, 3.9)) {
        val c = cut.project.clips.first { it.id != "B" && t >= it.start && t < it.end }
        same("source at $t", c.sourceTime(t), a.sourceTime(t)); same("place at $t", Keys.place(c, t - c.start).x, Keys.place(a, t).x)
    }
    val trim = TimelineOps.pack(TimelineOps.trimStart(p, "A", 1.0))
    trim.clip("A")!!.let { same("trim start", it.start, 0.0); same("trim duration", it.duration, 3.0); same("trim from", it.trimStart!!, 3.5); near("trim zoom", z(it), 2.0); near("trim x", x(it), -1.0, 1.0) }
    same("trim B", trim.clip("B")!!.start, 3.0)
    same("trim end", TimelineOps.trimEnd(p, "A", 99.0).clip("A")!!.duration, 5.3333)
    same("trim start before the file", TimelineOps.trimStart(p.copy(clips = listOf(a.copy(start = 5.0))), "A", 0.0).clip("A")!!.start, 5 - 2 / 1.5)
    val fast = TimelineOps.pack(TimelineOps.setSpeed(p, "A", 3.0))
    fast.clip("A")!!.let { same("speed duration", it.duration, 2.0); near("speed zoom", z(it), 0.0, 1.5); near("speed x", x(it), 0.0, 1.0) }
    same("speed B", fast.clip("B")!!.start, 2.0)
    val (twice, id) = TimelineOps.duplicate(p, "A")
    same("copy", twice.clip(id)!!.start, 4.0); same("B after copy", twice.clip("B")!!.start, 8.0)
    same("remove", TimelineOps.remove(p, setOf("A"), true).clip("B")!!.start, 0.0)
    val put = TimelineOps.insertOnMain(p, b.copy(id = "C"), 1.0)
    same("insert A", put.clip("A")!!.start, 0.0); same("insert C", put.clip("C")!!.start, 4.0); same("insert B", put.clip("B")!!.start, 6.0)
    val drag = TimelineOps.moveTo(p, "B", 0.5, magnet = true)
    same("drag B over A", drag.clipsOn(main).map { it.id }, listOf("A", "B"))
    same("drag B before A", TimelineOps.moveTo(p.copy(clips = listOf(a.copy(start = 2.0), b.copy(start = 6.0))), "B", 1.0, magnet = true).clipsOn(main).map { it.id }, listOf("B", "A"))
    val loose = TimelineOps.moveTo(p, "B", 1.0, magnet = false)
    same("no magnet: after the one under it", loose.clip("B")!!.start, 4.0)

    var rows = TimelineOps.create()
    fun add(type: String) { rows = TimelineOps.add(rows, Clip(type = type, id = TimelineOps.id("c"), start = 0.0, duration = 2.0, effect = if (type == "effect") "flash" else null)) }
    listOf("text", "image", "audio", "effect", "text", "image", "audio").forEach(::add)
    same("rows", rows.tracks.map { it.name }, listOf("เอฟเฟกต์", "ข้อความ 2", "ข้อความ", "ซ้อนภาพ", "ซ้อนภาพ 2", "วิดีโอหลัก", "เสียง", "เสียง 2"))
    same("prune", TimelineOps.prune(rows.copy(clips = emptyList())).tracks.map { it.kind }, listOf("video", "audio"))
    val card = MediaAsset(id = "card", kind = "image", source = "placeholder", slot = MediaAssetSlot(0.0, "a", "b"))
    val waiting = TimelineOps.append(TimelineOps.create(), card, 4.0)
    val filled = TimelineOps.fill(waiting, waiting.clips[0].id, file.copy(id = "short", duration = 1.0))
    filled.clips[0].let { same("slot slowed to half", it.speed, 0.5); same("slot shorter", it.duration, 2.0) }
    same("card gone", filled.assets.map { it.id }, listOf("short"))
}

private fun numbers() {
    val zoom = Moves.zoom(listOf(ZoomKey(0.0, 1.0, .5, .5), ZoomKey(.22, 1.16, .5, .45)), .11)!!
    same("zoom scale", zoom.scale, 1.08); same("zoom y", zoom.y, .475)
    val keys = listOf(PropKey(0.0, .5, "in-out"), PropKey(1.0, .7), PropKey(2.0, .2, "out"))
    near("keys", listOf(-1.0, 0.0, .25, .5, 1.0, 1.5, 3.0).map { Keys.value(keys, it, 9.0) }, .5, .5, .5125, .6, .7, .45, .2)
    val curve = ToneCurve.table(ToneCurve.shapes[0].second)
    same("curve", listOf(16, 64, 128, 192, 240).map { curve[it].toInt() and 255 }, listOf(11, 46, 128, 210, 245))
    same("noise", Ease.noise(31 * .5), .8559)
    Tear.source("clp_a1b2c3d4").let { same("tear 0", it(0), .3395); same("tear 1", it(1), .4099) }
    same("clock", listOf(TimeScale.clock(4.0), TimeScale.clock(4.25, 2), TimeScale.clock(64.1234567, 6), TimeScale.clock(.9999, 2)), listOf("00:04", "00:04.25", "01:04.123456", "00:00.99"))
    same("parse", listOf("4", "4,25", "1:02.5", "00:01:02.123456", "x", "1:", "1.2.3").map(TimeScale::parse), listOf(4.0, 4.25, 62.5, 62.123456, null, null, null))
    same("smallest tick", TimeScale.tick(TimeScale.MOST).step, 1e-6); same("largest tick", TimeScale.tick(TimeScale.LEAST).step, 120.0)
    var pps = TimeScale.LEAST
    while (pps < TimeScale.MOST) { val t = TimeScale.tick(pps); check(t.step / t.minor >= .99e-6 && t.decimals in 0..6 && "%.6f".format(t.step).toDouble() == t.step) { "tick $t" }; pps *= 1.07 }
    same("720p", listOf("9:16", "3:4", "1:1", "4:5", "16:9").map { sizeOf(it, 720) }, listOf(720 to 1280, 720 to 960, 720 to 720, 720 to 900, 1280 to 720))
    same("colours", listOf("#fff", "rgba(0,0,0,0.5)", "transparent", "#ffe34d").map { Ink.of(it)?.hex }, listOf("#ffffff", "#000000", null, "#ffe34d"))
}

private object Plain : TextRuler {
    override fun width(text: String, font: String, weight: Int, size: Double) = text.length * size / 2
    override fun words(text: String) = Regex("\\s+|\\S+").findAll(text).map { it.value }.toList()
    override fun letters(text: String) = text.map { it.toString() }
}

private fun text() {
    val st = TextStyle(font = "kanit", size = 100.0, weight = 700.0, color = "#fff", align = "center", lineHeight = 1.2, maxWidth = .5, secondLineScale = .6)
    val l = TextLines("aaaa bbbb cc\nsecond", st, listOf("bb", "bbbb"), 1080.0, Plain)
    same("wrap", l.lines.map { it.text }, listOf("aaaa bbbb", "cc", "second"))
    same("second size", l.lines[2].size, 60.0); same("second weight", l.lines[2].weight, 500); same("height", l.height, 120.0 + 120 + 72)
    same("highlight", l.lines[0].runs.map { it.text to it.lit }, listOf("aaaa " to false, "bbbb" to true))
    same("long word stays", TextLines("wwwwwwwwwwwwwwwwwwww", st, emptyList(), 1080.0, Plain).lines.size, 1)
    same("empty line kept", TextLines("a\n\nb", st, emptyList(), 1080.0, Plain).lines.size, 3)
}

private fun sound() {
    val v = MediaAsset(id = "v", kind = "video", duration = 60.0, hasAudio = true)
    val m = MediaAsset(id = "m", kind = "audio", duration = 10.0)
    var p = TimelineOps.create().copy(assets = listOf(v, m))
    val main = p.main.id
    val row = p.tracks.first { it.kind == "audio" }.id
    p = p.copy(clips = listOf(Clip(type = "video", id = "1", trackId = main, start = 2.0, duration = 2.0, assetId = "v", volume = 1.0), Clip(type = "video", id = "2", trackId = main, start = 4.3, duration = 1.0, assetId = "v", volume = 1.0),
        Clip(type = "audio", id = "3", trackId = row, start = 0.0, duration = 8.0, assetId = "m", volume = .5, duck = true, loop = true, fadeIn = 1.0, fadeOut = 1.0)))
    val s = SoundLevels(p)
    val music = s.voices.single { it.ducks }
    same("speech joined", s.speech.size, 1)
    near("ducking", listOf(0.0, .5, 1.0, 1.925, 2.0, 4.15, 5.3, 5.375, 5.45, 7.5, 8.0).map { s.level(music, it) }, 0.0, .25, .5, .33, .16, .16, .16, .33, .5, .25, 0.0)
    same("micro fade", s.voices.first { !it.ducks }.fadeIn, .012)
    same("muted row", SoundLevels(p.copy(tracks = p.tracks.map { if (it.id == main) it.copy(muted = true) else it })).voices.size, 1)
}

private fun format(path: String) {
    val json = File(path).readText().split("```json").drop(1).map { it.substringBefore("```") }.first { "\"tracks\"" in it && "\"clips\"" in it }
    val r = ProjectJson.read(json)
    check(r.project.clips.isNotEmpty() && r.project.tracks.isNotEmpty()) { "example not read" }
    val again = ProjectJson.read(ProjectJson.write(r.project, r.source))
    same("round trip", again.project, r.project)
    val strange = json.replaceFirst("{", "{\"later\":{\"a\":1},").replace(Regex("(\"clips\": \\[\\s*\\{)"), "$1\"newField\":[1,2],")
    val kept = ProjectJson.write(ProjectJson.read(strange).let { it.project.copy(name = "x") }, ProjectJson.read(strange).source)
    same("unknown field of the project", "\"later\":{\"a\":1}" in kept, true); same("unknown field of a clip", "\"newField\":[1,2]" in kept, true); same("changed name", "\"name\":\"x\"" in kept, true)
    val c = r.project.clips.first()
    val less = ProjectJson.write(r.project.copy(clips = listOf(c.copy(transition = null, zoom = null))), r.source)
    same("a removed field stays away", "\"transition\"" in less, false)
    println("example: ${r.project.clips.size} clips, ${"%.2f".format(r.project.length)} s")
}

fun main(args: Array<String>) {
    appendix(args[0]); timeline(); numbers(); text(); sound(); format(args[0])
    println("$passed right, $failed wrong")
    exitProcess(if (failed > 0) 1 else 0)
}
