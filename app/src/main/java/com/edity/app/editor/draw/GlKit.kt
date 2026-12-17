package com.edity.app.editor.draw

import android.opengl.GLES11Ext
import android.opengl.GLES30
import com.edity.app.editor.engine.Ink

/** The compiled passes and the spare sheets of one drawing context */
internal class GlKit {
    enum class Pipe(val source: String, val over: Boolean) {
        Solid(Shaders.SOLID, true), Layer(Shaders.LAYER, true), Picture(Shaders.PICTURE, true), Edge(Shaders.EDGE, true),
        Copy(Shaders.COPY, false), Blur(Shaders.BLUR, false), Blend(Shaders.BLEND, false), Grey(Shaders.GREY, false), Oes(Shaders.OES, false),
    }

    class Program(val id: Int) {
        private val places = HashMap<String, Int>()
        fun at(name: String) = places.getOrPut(name) { GLES30.glGetUniformLocation(id, name) }
        fun set(name: String, v: Vec) = GLES30.glUniform4f(at(name), v.x, v.y, v.z, v.w)
    }

    private val programs = HashMap<Pipe, Program>()
    private val array = IntArray(1).also { GLES30.glGenVertexArrays(1, it, 0) }[0]
    private val free = HashMap<Long, ArrayDeque<Sheet>>()

    fun program(p: Pipe) = programs.getOrPut(p) {
        Program(Gl.program(Shaders.VERTEX, p.source)).also { made ->
            GLES30.glUseProgram(made.id)
            // which texture unit a name reads
            mapOf("tex" to 0, "layer" to 1, "curve" to 2, "cut" to 3).forEach { (n, unit) -> made.at(n).let { if (it >= 0) GLES30.glUniform1i(it, unit) } }
        }
    }

    fun sheet(w: Int, h: Int): Sheet {
        val id = Gl.texture()
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, id)
        Gl.clamp(GLES30.GL_TEXTURE_2D)
        GLES30.glTexImage2D(GLES30.GL_TEXTURE_2D, 0, GLES30.GL_RGBA8, w, h, 0, GLES30.GL_RGBA, GLES30.GL_UNSIGNED_BYTE, null)
        val f = IntArray(1)
        GLES30.glGenFramebuffers(1, f, 0)
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, f[0])
        GLES30.glFramebufferTexture2D(GLES30.GL_FRAMEBUFFER, GLES30.GL_COLOR_ATTACHMENT0, GLES30.GL_TEXTURE_2D, id, 0)
        return Sheet(id, f[0], w, h)
    }

    private fun key(w: Int, h: Int) = w.toLong() shl 32 or h.toLong()
    fun take(w: Int, h: Int): Sheet = free[key(w, h)]?.removeLastOrNull() ?: sheet(w, h)
    fun give(s: Sheet?) { if (s != null) free.getOrPut(key(s.width, s.height)) { ArrayDeque() }.addLast(s) }

    /** not more than a frame needs stays around */
    fun trim() {
        if (free.values.sumOf { it.size } <= 24) return
        free.values.forEach { l -> l.forEach(Sheet::release) }
        free.clear()
    }

    fun copyOes(oes: Int, matrix: FloatArray, into: Sheet) {
        val p = program(Pipe.Oes)
        GLES30.glUseProgram(p.id)
        GLES30.glUniformMatrix4fv(p.at("matrix"), 1, false, matrix, 0)
        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, oes)
        Painter(this, into).full(Pipe.Oes)
        GLES30.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, 0)
    }

    internal fun bindArray() = GLES30.glBindVertexArray(array)

    fun release() {
        programs.values.forEach { GLES30.glDeleteProgram(it.id) }
        free.values.forEach { l -> l.forEach(Sheet::release) }
        free.clear()
        GLES30.glDeleteVertexArrays(1, intArrayOf(array), 0)
    }
}

internal class Vec(val x: Float = 0f, val y: Float = 0f, val z: Float = 0f, val w: Float = 0f) {
    constructor(x: Double, y: Double, z: Double, w: Double) : this(x.toFloat(), y.toFloat(), z.toFloat(), w.toFloat())
    constructor(b: Box) : this(b.x, b.y, b.w, b.h)
    companion object {
        fun ink(c: Ink, alpha: Double = 1.0): Vec { val a = c.a * alpha.toFloat(); return Vec(c.r * a, c.g * a, c.b * a, a) }
    }
}

/** the outline a quad is cut to, in the clip's own space */
internal sealed interface Edge {
    data object None : Edge
    data class Rect(val box: Box) : Edge
    data class Round(val box: Box, val radius: Double) : Edge
    data class Circle(val box: Box, val radius: Double) : Edge
    data class Cut(val box: Box, val mask: Sheet) : Edge
}

/** [fill] 1 = only the see-through part of the texture counts, filled with [colour] */
internal class Shape(val edge: Edge = Edge.None, val reveal: Box? = null, val alpha: Double = 1.0, val colour: Ink? = null, val bright: Double = 1.0, val fill: Boolean = false) {
    fun with(alpha: Double) = Shape(edge, reveal, alpha, colour, bright, fill)
}

/** the numbers of the picture pass */
internal class PictureNumbers(
    var uvm: Vec = Vec(1f, 0f, 0f, 1f), var uvo: Vec = Vec(), var crop: Vec = Vec(0f, 0f, 1f, 1f), var size: Vec = Vec(1f, 1f, 0f, 0f), var basic: Vec = Vec(1f, 1f, 1f, 0f), var tone: Vec = Vec(),
    var detail: Vec = Vec(), var flags: Vec = Vec(), var key: Vec = Vec(), var keyOpt: Vec = Vec(), var mask: Vec = Vec(), var maskOpt: Vec = Vec(), var hsl: FloatArray? = null, var curve: Sheet? = null,
) {
    fun copy() = PictureNumbers(uvm, uvo, crop, size, basic, tone, detail, flags, key, keyOpt, mask, maskOpt, hsl, curve)
}

/** Lays quads on one sheet. [scale], [dx] and [dy] map output px onto it, so a layer can be smaller than the frame or reach past its edges */
internal class Painter(private val kit: GlKit, private val fbo: Int, private val w: Int, private val h: Int, private val scale: Double = 1.0, private val dx: Double = 0.0, private val dy: Double = 0.0, private val flip: Boolean = false) {
    constructor(kit: GlKit, sheet: Sheet, scale: Double = 1.0, dx: Double = 0.0, dy: Double = 0.0) : this(kit, sheet.fbo, sheet.width, sheet.height, scale, dx, dy)

    private fun bind() {
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, fbo)
        GLES30.glViewport(0, 0, w, h)
    }

    fun clear(c: Ink = Ink(0f, 0f, 0f, 0f)): Painter {
        bind()
        GLES30.glClearColor(c.r * c.a, c.g * c.a, c.b * c.a, c.a)
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT)
        return this
    }

    /**
     * [m] turns the quad's units into output px, [clip] the clip's units, where the outline is measured.
     * [soft] adds a px around so the edge can be smoothed.
     */
    fun quad(pipe: GlKit.Pipe, rect: Box, m: Affine = Affine(), clip: Affine = m, shape: Shape = Shape(), picture: PictureNumbers? = null, uv: Box = Box(0.0, 0.0, 1.0, 1.0), tex: Sheet? = null, soft: Boolean = true) {
        if (rect.w <= 0 || rect.h <= 0) return
        bind()
        val p = begin(pipe)
        val back = clip.inverse()
        val reach = if (soft) 1 / maxOf(1e-4, minOf(m.across, m.down)) else 0.0
        place(p, Vec(rect), Vec(m.a, m.b, m.c, m.d), Vec(m.tx, m.ty, scale, reach), Vec(back.a, back.b, back.c, back.d), Vec(back.tx, back.ty, 0.0, 0.0), Vec(uv))
        val r = shape.reveal
        p.set("reveal", if (r == null) Vec(0f, 0f, -1f, -1f) else Vec(r.x, r.y, maxOf(0.0, r.w), maxOf(0.0, r.h)))
        var kind = 0.0
        var radius = 0.0
        when (val e = shape.edge) {
            Edge.None -> {}
            is Edge.Rect -> { kind = 1.0; p.set("box", Vec(e.box)) }
            is Edge.Round -> { kind = 2.0; p.set("box", Vec(e.box)); radius = minOf(e.radius, e.box.w / 2, e.box.h / 2) }
            is Edge.Circle -> { kind = 3.0; p.set("box", Vec(e.box)); radius = e.radius }
            is Edge.Cut -> { kind = 4.0; p.set("box", Vec(e.box)); texture(3, e.mask.id) }
        }
        p.set("px", Vec(clip.across * scale, clip.down * scale, kind, radius))
        p.set("colour", shape.colour?.let { Vec.ink(it) } ?: Vec())
        p.set("opt", Vec(shape.alpha, shape.bright, if (shape.fill) 1.0 else 0.0, 0.0))
        if (picture != null) {
            p.set("uvm", picture.uvm); p.set("uvo", picture.uvo); p.set("crop", picture.crop); p.set("size", picture.size); p.set("basic", picture.basic); p.set("tone", picture.tone)
            p.set("detail", picture.detail); p.set("flags", picture.flags); p.set("key", picture.key); p.set("keyOpt", picture.keyOpt); p.set("mask", picture.mask); p.set("maskOpt", picture.maskOpt)
            picture.hsl?.let { GLES30.glUniform4fv(p.at("hsl[0]"), 6, it, 0) }
            picture.curve?.let { texture(2, it.id) }
        }
        tex?.let { texture(0, it.id) }
        GLES30.glDrawArrays(GLES30.GL_TRIANGLE_STRIP, 0, 4)
    }

    /** the whole sheet in one go */
    fun full(pipe: GlKit.Pipe, a: Vec = Vec(), b: Vec = Vec(), tex: Sheet? = null, layer: Sheet? = null) {
        bind()
        val p = begin(pipe)
        place(p, Vec(0f, 0f, 1f, 1f), Vec(w.toFloat(), 0f, 0f, h.toFloat()), Vec(0f, 0f, 1f, 0f), Vec(1f, 0f, 0f, 1f), Vec(), Vec(0f, 0f, 1f, 1f), still = true)
        p.set("a", a)
        p.set("b", b)
        tex?.let { texture(0, it.id) }
        layer?.let { texture(1, it.id) }
        GLES30.glDrawArrays(GLES30.GL_TRIANGLE_STRIP, 0, 4)
    }

    fun fill(c: Ink, alpha: Double = 1.0) = quad(GlKit.Pipe.Solid, Box(-dx, -dy, w / scale, h / scale), shape = Shape(alpha = alpha, colour = c), soft = false)

    private fun begin(pipe: GlKit.Pipe): GlKit.Program {
        kit.bindArray()
        val p = kit.program(pipe)
        GLES30.glUseProgram(p.id)
        if (pipe.over) {
            GLES30.glEnable(GLES30.GL_BLEND)
            GLES30.glBlendFunc(GLES30.GL_ONE, GLES30.GL_ONE_MINUS_SRC_ALPHA)
        } else GLES30.glDisable(GLES30.GL_BLEND)
        return p
    }

    private fun place(p: GlKit.Program, rect: Vec, m: Vec, o: Vec, im: Vec, io: Vec, uv: Vec, still: Boolean = false) {
        p.set("rect", rect); p.set("m", m); p.set("o", o); p.set("im", im); p.set("io", io); p.set("uv", uv)
        p.set("v", Vec(if (still) 0f else dx.toFloat(), if (still) 0f else dy.toFloat(), w.toFloat(), h.toFloat()))
        GLES30.glUniform1f(p.at("flip"), if (flip) -1f else 1f)
    }

    private fun texture(unit: Int, id: Int) {
        GLES30.glActiveTexture(GLES30.GL_TEXTURE0 + unit)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, id)
    }
}

/** keeps what was used last, up to a size. What this frame and the one before it showed stays whatever it weighs, or it would be read anew for every frame */
internal class Keep<V>(private val limit: Long, private val drop: (V) -> Unit) {
    private class Held<V>(val value: V, val bytes: Long, var frame: Int)
    private val items = LinkedHashMap<Any, Held<V>>(16, 0.75f, true)
    private var total = 0L
    private var frame = 0

    /** a new frame begins */
    fun next() { frame++ }

    operator fun get(key: Any): V? = items[key]?.also { it.frame = frame }?.value

    fun put(key: Any, v: V, bytes: Int): V {
        items.remove(key)?.let { total -= it.bytes; drop(it.value) }
        items[key] = Held(v, bytes.toLong(), frame)
        total += bytes
        if (total > limit) {
            val i = items.entries.iterator()
            while (i.hasNext() && total > limit * 3 / 4) {
                val e = i.next()
                if (e.key == key || e.value.frame >= frame - 1) continue
                total -= e.value.bytes
                drop(e.value.value)
                i.remove()
            }
        }
        return v
    }

    fun empty() {
        items.values.forEach { drop(it.value) }
        items.clear()
        total = 0
    }
}
