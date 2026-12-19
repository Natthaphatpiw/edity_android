package com.edity.app.editor.draw

import com.edity.app.core.generated.Clip
import com.edity.app.core.generated.CropRect
import com.edity.app.core.generated.CurvePoint
import com.edity.app.core.generated.MediaAsset
import com.edity.app.core.generated.Project
import com.edity.app.core.generated.TextStyle
import com.edity.app.editor.engine.CutMix
import com.edity.app.editor.engine.Cuts
import com.edity.app.editor.engine.Ink
import com.edity.app.editor.engine.Keys
import com.edity.app.editor.engine.Moves
import com.edity.app.editor.engine.TextLines
import com.edity.app.editor.engine.ToneCurve
import com.edity.app.editor.engine.covers
import com.edity.app.editor.engine.end
import com.edity.app.editor.engine.isAudio
import com.edity.app.editor.engine.isVideo
import com.edity.app.editor.engine.look
import com.edity.app.editor.engine.main
import com.edity.app.editor.engine.sourceTime
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

/** One picture ready to draw: a still, or the frame of a video that belongs to a moment */
internal class PictureSource(val sheet: Sheet, val width: Int, val height: Int, val turn: Int = 0, val stamp: Any = sheet.id) {
    /** where a point of the shown picture (0…1) lies on the sheet */
    fun numbers() = when (((turn % 360) + 360) % 360) {
        90 -> PictureNumbers(uvm = Vec(0f, -1f, 1f, 0f), uvo = Vec(0f, 1f))
        180 -> PictureNumbers(uvm = Vec(-1f, 0f, 0f, -1f), uvo = Vec(1f, 1f))
        270 -> PictureNumbers(uvm = Vec(0f, 1f, -1f, 0f), uvo = Vec(1f, 0f))
        else -> PictureNumbers()
    }
}

/** Where the drawing gets its pictures. The player hands over what it has; the export waits for the exact frame. Null = not drawn this time */
internal interface FrameSources {
    fun video(clip: Clip, asset: MediaAsset, seconds: Double): PictureSource?
    fun image(asset: MediaAsset): PictureSource?
}

/**
 * Draws a project at a moment (EDITOR_FORMAT 2 and 3). The player, the export and the covers all call [draw] and nothing else draws
 * a frame, so what is seen is what is saved. Belongs to the thread of its drawing context.
 */
internal class FrameRenderer(val kit: GlKit) {
    /** text, stickers, cut-outs and torn paper, drawn once and used until they change */
    val drawn = Keep<Sheet>(PictureRoom.here.drawn) { it.release() }
    private val texts = Keep<TextLines>(4L shl 20) {}

    var W = 0.0; private set
    var H = 0.0; private set
    /** px per px at 1080 */
    var k = 1.0; private set
    var t = 0.0; private set
    private lateinit var canvas: Sheet
    /** where the clips of the last frame sat, the lowest first */
    val boxes = ArrayList<LayerBox>()

    val sheet get() = Painter(kit, canvas)
    val current get() = canvas
    val frame get() = Box(0.0, 0.0, W, H)

    /** The finished frame is the caller's until it is given back with `kit.give` */
    fun draw(p: Project, at: Double, width: Int, height: Int, from: FrameSources, watermark: String? = null): Sheet {
        W = width.toDouble()
        H = height.toDouble()
        k = min(W, H) / 1080
        t = at
        boxes.clear()
        drawn.next()
        canvas = kit.take(width, height)
        sheet.clear(if (p.background == "blur") Ink.Black else Ink.of(p.background)?.copy(a = 1f) ?: Ink.Black)

        val rows = HashMap<String, Int>()
        p.tracks.forEachIndexed { i, r -> rows.putIfAbsent(r.id, i) }
        val main = p.main.id
        val now = p.clips.filter { c -> !c.isAudio && c.start <= at && at < c.end && rows[c.trackId]?.let { p.tracks[it].hidden } != true }.sortedByDescending { rows[it.trackId] ?: 0 }
        val cuts = Cuts(p)
        fun picture(c: Clip): PictureSource? {
            val a = p.assets.firstOrNull { it.id == c.assetId } ?: return null
            return if (c.isVideo) from.video(c, a, c.sourceTime(at)) else from.image(a)
        }
        for (c in now) when (c.type) {
            "video", "image" -> {
                val src = picture(c) ?: continue
                val inside = Cuts.progress(c, at)
                if (inside == null) media(p, c, src, c.trackId == main) else {
                    // the clip going out is past its end: its footage goes on, or its last frame holds
                    val a = cuts.out[c.id]
                    cut(p, c.transition!!.type, inside, a, a?.let { picture(it) }, c, src, c.trackId == main)
                }
            }
            "text" -> text(c)
            "sticker" -> sticker(c)
            "effect" -> effect(c)
        }
        if (watermark != null) watermark(watermark)
        kit.trim()
        return canvas
    }

    // ---- passes

    class Layer(val sheet: Sheet, val box: Box)

    /** Draws on an empty sheet and blurs it, [sigma] in output px. Nothing is held at the edges: a blurred picture fades out there, as on the website */
    fun blurred(sigma: Double, around: Box, paint: (Painter) -> Unit): Layer? {
        val reach = ceil(3 * sigma) + 2
        val area = around.grown(reach).meet(frame.grown(reach * 2)) ?: return null
        if (area.w < 1 || area.h < 1) return null
        var f = if (sigma >= 8) 0.5 else 1.0
        fun even(v: Double) = max(8, ceil(v / 8).toInt() * 8)
        var w = even(area.w * f)
        var h = even(area.h * f)
        val x = floor(area.x)
        val y = floor(area.y)
        val box = Box(x, y, w / f, h / f)
        var s = kit.take(w, h)
        paint(Painter(kit, s, f, -x, -y).clear())
        fun pass(pipe: GlKit.Pipe, a: Vec, w: Int, h: Int) {
            val next = kit.take(w, h)
            Painter(kit, next).full(pipe, a, tex = s)
            kit.give(s)
            s = next
        }
        while (sigma * f > 4 && w >= 16 && h >= 16) {
            w /= 2
            h /= 2
            f /= 2
            pass(GlKit.Pipe.Copy, Vec(), w, h)
        }
        val small = sigma * f
        pass(GlKit.Pipe.Blur, Vec(1.0 / w, 0.0, small, ceil(small * 3)), w, h)
        pass(GlKit.Pipe.Blur, Vec(0.0, 1.0 / h, small, ceil(small * 3)), w, h)
        return Layer(s, box)
    }

    /** one part of a clip; [done] when its layer may be used again */
    class Step(val scrap: Sheet? = null, val paint: (Painter, Double) -> Unit)

    /** Lays the parts of a clip on the frame, each mixed with what is under it when the clip has a blend mode */
    private fun lay(steps: List<Step>, alpha: Double, blend: String?) {
        val mode = modes.indexOf(blend) + 1
        for (s in steps) {
            if (mode == 0) s.paint(sheet, alpha) else {
                val layer = kit.take(canvas.width, canvas.height)
                s.paint(Painter(kit, layer).clear(), 1.0)
                redraw(GlKit.Pipe.Blend, Vec(mode.toDouble(), alpha, 1.0, 0.0), layer)
                kit.give(layer)
            }
            kit.give(s.scrap)
        }
    }

    /** the whole frame goes through one pass and comes out as the new frame */
    fun redraw(pipe: GlKit.Pipe, a: Vec, layer: Sheet? = null) {
        val next = kit.take(canvas.width, canvas.height)
        Painter(kit, next).full(pipe, a, tex = canvas, layer = layer)
        swap(next)
    }

    /** the frame again, moved or scaled, over black */
    fun redraw(m: Affine) {
        val next = kit.take(canvas.width, canvas.height)
        Painter(kit, next).clear(Ink.Black).quad(GlKit.Pipe.Layer, frame, m, tex = canvas, soft = false)
        swap(next)
    }

    fun swap(next: Sheet) {
        kit.give(canvas)
        canvas = next
    }

    // ---- one video or picture

    /** everything the parts of one clip need to be drawn. [sigma] output px, 0 = sharp */
    class Shot(val clip: Clip, val source: PictureSource, val rect: Box, val m: Affine, val reveal: Box?, val numbers: PictureNumbers, val sigma: Double, val staged: Boolean, val tex: Sheet = source.sheet) {
        fun with(rect: Box, numbers: PictureNumbers, tex: Sheet) = Shot(clip, source, rect, m, reveal, numbers, sigma, staged, tex)
    }

    /**
     * [plain]: drawn on a layer of its own for a transition, so its blend mode waits until the layer is put down.
     * [at]: the moment its animation, keys and zoom are read at (a clip going out is past its end and holds its last pose).
     */
    private fun media(p: Project, c: Clip, src: PictureSource, onMain: Boolean, plain: Boolean = false, at: Double? = null) {
        val te = at ?: t
        val move = Moves.of(c, te, W, H)
        val place = Keys.place(c, te - c.start)
        val zoom = Moves.zoom(c.zoom, te - c.start)
        val edge = if (onMain) "none" else c.frame ?: "none"
        val framed = edge != "none"

        // the part of the picture left after the crop, as shares of it
        val cut = c.crop ?: CropRect()
        val left = cut.left.coerceIn(0.0, 1.0)
        val top = cut.top.coerceIn(0.0, 1.0)
        val cw = max(0.05, 1 - left - cut.right.coerceIn(0.0, 1.0))
        val ch = max(0.05, 1 - top - cut.bottom.coerceIn(0.0, 1.0))
        val sw = src.width * cw
        val sh = src.height * ch
        if (sw <= 0 || sh <= 0) return
        val cover = max(W / sw, H / sh)
        val fit = if (c.covers) cover else min(W / sw, H / sh)
        val w = sw * fit
        val h = sh * fit
        val rect = Box.around(w, h)

        val bare = src.numbers()
        bare.crop = Vec(min(left, 1 - cw), min(top, 1 - ch), cw, ch)
        bare.size = Vec(w, h, 1 / 1080.0, src.width.toDouble() / src.height / 1080)
        bare.uvo = Vec(bare.uvo.x, bare.uvo.y, if (c.flipH == true) 1f else 0f, if (c.flipV == true) 1f else 0f)
        val staged = PictureGrade.isStaged(c)
        val pic = bare.copy()
        val onScreen = min(sw, max(16.0, w * place.scale * move.scale * (zoom?.scale ?: 1.0)))
        PictureGrade.apply(c, framed, t, onScreen, onScreen * sh / sw, pic)
        if (!ToneCurve.isStraight(c.look.curve)) pic.curve = curve(c.look.curve!!)

        if (onMain && !c.covers && p.background == "blur") {
            val back = Box((W - sw * cover) / 2 - 20 * k, (H - sh * cover) / 2 - 20 * k, sw * cover + 40 * k, sh * cover + 40 * k)
            blurred(30 * k, back) { it.quad(GlKit.Pipe.Picture, back, picture = if (staged) pic else bare, tex = src.sheet, soft = false) }?.let { l ->
                sheet.quad(GlKit.Pipe.Layer, l.box, shape = Shape(bright = 0.75), tex = l.sheet, soft = false)
                kit.give(l.sheet)
            }
        }

        val alpha = (place.opacity * move.alpha).coerceIn(0.0, 1.0)
        val x = place.x * W + move.dx
        val y = place.y * H + move.dy
        var m = Affine()
        if (zoom != null) m = m.about(zoom.x * W, zoom.y * H, zoom.scale)
        val s = place.scale * move.scale
        m = m.move(x, y).turn(place.rotation + move.rot).scale(s * move.scaleX, s * move.scaleY)

        val air = if (framed) min(w, h) * 0.12 else 0.0
        val reveal = if (move.wipe < 1) Box(-w / 2 - air, -h / 2 - air, (w + air * 2) * move.wipe, h + air * 4)
        else if (move.split < 1) ((w + air * 2) * move.split).let { Box(-it / 2, -h / 2 - air, it, h + air * 4) } else null

        if (abs(m.area) > 1e-9 && alpha > 0) {
            val sigma = (c.look.blur + move.blur) * k
            val shot = Shot(c, src, rect, m, reveal, pic, if (sigma > 0.3) sigma else 0.0, staged)
            lay(if (framed) framed(shot, edge, k / max(0.05, place.scale)) else listOf(picture(shot, Edge.Rect(rect))), alpha, if (plain) null else c.blend)
        }
        if (move.flash > 0) sheet.fill(Ink.White, move.flash)
        if (move.dark > 0) sheet.fill(Ink.Black, move.dark)
        if (at == null) boxes += LayerBox(c.id, x, y, min(w * s, W * 4), min(h * s, H * 4), place.rotation)
    }

    // ---- a cut with a transition

    /** what [paint] draws lands on an empty sheet of the whole frame instead of the frame */
    private fun apart(paint: () -> Unit): Sheet {
        val frame = canvas
        canvas = kit.take(frame.width, frame.height)
        sheet.clear()
        paint()
        return canvas.also { canvas = frame }
    }

    /** A clip inside its transition: it, and the clip going out before it when there is one, are each drawn whole on a layer; the transition places the two */
    private fun cut(p: Project, type: String, at: Double, a: Clip?, srcA: PictureSource?, b: Clip, srcB: PictureSource, onMain: Boolean) {
        val lb = apart { media(p, b, srcB, onMain, plain = true) }
        val la = if (a != null && srcA != null) apart { media(p, a, srcA, onMain, plain = true, at = a.end - 1e-4) } else null
        // on the main row things turn around the middle of the frame, elsewhere around the clip coming in
        val pose = if (onMain) null else Keys.place(b, t - b.start)
        val px = (pose?.x ?: 0.5) * W
        val py = (pose?.y ?: 0.5) * H
        for (step in CutMix.steps(type, at, la != null, W, H, px, py)) when (step) {
            is CutMix.Step.A -> if (la != null) put(la, step.place, null, px, py, a?.blend)
            is CutMix.Step.B -> put(lb, step.place, step.only, px, py, b.blend)
            is CutMix.Step.Fill -> if (step.alpha > 0.002) sheet.fill(if (step.white) Ink.White else Ink.Black, step.alpha.coerceIn(0.0, 1.0))
        }
        kit.give(lb)
        kit.give(la)
    }

    private fun put(layer: Sheet, place: CutMix.Place, only: CutMix.Reveal?, px: Double, py: Double, blend: String?) {
        val alpha = place.alpha.coerceIn(0.0, 1.0)
        if (alpha <= 0.002) return
        val sigma = (place.blur * k).takeIf { it > 0.2 } ?: 0.0
        // a blurred frame goes soft and see-through at its edges; a little extra size hides that
        val s = place.scale * (if (sigma > 0) 1 + sigma * 3 / min(W, H) else 1.0)
        var m = Affine().move(place.dx, place.dy)
        if (s != 1.0 || place.rot != 0.0) m = m.move(px, py).turn(place.rot).scale(s).move(-px, -py)
        val edge = if (only is CutMix.Reveal.Circle) Edge.Circle(Box(only.x - only.r, only.y - only.r, only.r * 2, only.r * 2), only.r) else Edge.None
        val part = (only as? CutMix.Reveal.Rect)?.box
        val whole = frame
        if (sigma <= 0) return lay(listOf(Step { q, a -> q.quad(GlKit.Pipe.Layer, whole, m, clip = Affine(), shape = Shape(edge, part, a), tex = layer, soft = false) }), alpha, blend)
        val soft = blurred(sigma, m.box(whole)) { it.quad(GlKit.Pipe.Layer, whole, m, tex = layer, soft = false) } ?: return
        lay(listOf(Step(soft.sheet) { q, a -> q.quad(GlKit.Pipe.Layer, soft.box, shape = Shape(edge, part, a), tex = soft.sheet, soft = false) }), alpha, blend)
    }

    /** the picture inside an edge, blurred first when it has to be */
    fun picture(s: Shot, edge: Edge): Step {
        if (s.sigma <= 0) return Step { p, a -> p.quad(GlKit.Pipe.Picture, s.rect, s.m, shape = Shape(edge, s.reveal, a), picture = s.numbers, tex = s.tex) }
        val l = blurred(s.sigma, s.m.box(s.rect)) { it.quad(GlKit.Pipe.Picture, s.rect, s.m, shape = Shape(Edge.Rect(s.rect)), picture = s.numbers, tex = s.tex) } ?: return Step { _, _ -> }
        // a blurred picture spills over its own edge, but not over the edge of a frame
        val limit = if (edge is Edge.Rect) Edge.None else edge
        return Step(l.sheet) { p, a -> p.quad(GlKit.Pipe.Layer, l.box, clip = s.m, shape = Shape(limit, s.reveal, a), tex = l.sheet, soft = false) }
    }

    private fun curve(points: List<CurvePoint>) = listOf("curve", points).let { drawn[it] ?: drawn.put(it, Gl.table(ToneCurve.table(points)), 256) }

    fun lines(text: String, st: TextStyle, highlights: List<String>, tracking: Double): TextLines {
        val key = listOf(text, st, highlights, W / k, tracking)
        return texts[key] ?: texts.put(key, TextLines(text, st, highlights, W / k, VideoFonts, tracking), 2000 + text.length * 400)
    }

    fun release() {
        drawn.empty()
        kit.release()
    }

    private companion object { val modes = listOf("screen", "lighten", "multiply", "darken", "overlay", "soft-light", "hard-light", "difference") }
}
