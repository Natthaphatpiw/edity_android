package com.edity.app.shared

import android.graphics.Bitmap
import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.core.graphics.createBitmap
import kotlin.math.abs

/** A QR code, sharp at any size. Give it a square through [modifier] and keep white around it */
@Composable
fun QrPicture(text: String, modifier: Modifier = Modifier, label: String = "คิวอาร์โค้ด") {
    val dots = remember(text) { qrDots(text) } ?: return
    Canvas(modifier.semantics { contentDescription = label }) {
        val k = size.minDimension / dots.size
        dots.forEachIndexed { y, row -> row.forEachIndexed { x, on -> if (on) drawRect(Color.Black, Offset(x * k, y * k), Size(k + 0.6f, k + 0.6f)) } }
    }
}

/** the same as a picture to save or print, with the white edge a reader needs */
fun qrBitmap(text: String, side: Int = 1024): Bitmap? {
    val dots = qrDots(text) ?: return null
    val k = side / (dots.size + 8)
    val edge = (side - k * dots.size) / 2
    val bitmap = createBitmap(side, side)
    val canvas = android.graphics.Canvas(bitmap)
    canvas.drawColor(android.graphics.Color.WHITE)
    val black = Paint().apply { color = android.graphics.Color.BLACK }
    dots.forEachIndexed { y, row -> row.forEachIndexed { x, on -> if (on) canvas.drawRect((edge + x * k).toFloat(), (edge + y * k).toFloat(), (edge + x * k + k).toFloat(), (edge + y * k + k).toFloat(), black) } }
    return bitmap
}

/**
 * The dark squares of a QR code for up to 213 bytes: byte mode, error level M, versions 1 to 10 (ISO 18004).
 * Null when [text] is longer. Written here because the project takes no library for it.
 */
fun qrDots(text: String): Array<BooleanArray>? {
    val bytes = text.toByteArray()
    val version = (1..10).firstOrNull { bytes.size + (if (it < 10) 2 else 3) <= dataWords(it) } ?: return null
    val code = interleave(dataOf(bytes, version), version)
    return (0..7).map { QrGrid(version).apply { fill(code, it) } }.minBy { it.penalty() }.dark
}

private val Total = intArrayOf(26, 44, 70, 100, 134, 172, 196, 242, 292, 346)
private val Ecc = intArrayOf(10, 16, 26, 18, 24, 16, 18, 22, 22, 26)
private val Blocks = intArrayOf(1, 1, 1, 2, 2, 4, 4, 4, 5, 5)
private fun dataWords(v: Int) = Total[v - 1] - Ecc[v - 1] * Blocks[v - 1]

private fun dataOf(bytes: ByteArray, version: Int): IntArray {
    val bits = ArrayList<Int>()
    fun put(value: Int, n: Int) { for (i in n - 1 downTo 0) bits += value shr i and 1 }
    put(4, 4)
    put(bytes.size, if (version < 10) 8 else 16)
    bytes.forEach { put(it.toInt() and 255, 8) }
    val room = dataWords(version) * 8
    put(0, minOf(4, room - bits.size))
    put(0, (8 - bits.size % 8) % 8)
    var pad = 0xEC
    while (bits.size < room) { put(pad, 8); pad = pad xor 0xFD }
    return IntArray(room / 8) { i -> (0..7).fold(0) { a, b -> a shl 1 or bits[i * 8 + b] } }
}

/** splits the data into blocks, adds each block's check words, and takes them in turn */
private fun interleave(data: IntArray, version: Int): IntArray {
    val ecc = Ecc[version - 1]
    val n = Blocks[version - 1]
    val short = data.size / n
    val longOnes = data.size % n
    val divisor = divisor(ecc)
    var at = 0
    val blocks = List(n) { i -> data.copyOfRange(at, at + short + if (i >= n - longOnes) 1 else 0).also { at += it.size } }
    val checks = blocks.map { remainder(it, divisor) }
    val out = ArrayList<Int>()
    for (i in 0..short) blocks.forEach { if (i < it.size) out += it[i] }
    for (i in 0 until ecc) checks.forEach { out += it[i] }
    return out.toIntArray()
}

private fun times(a: Int, b: Int): Int {
    var z = 0
    for (i in 7 downTo 0) {
        z = z shl 1 xor (z ushr 7) * 0x11D
        z = z xor (b ushr i and 1) * a
    }
    return z
}

private fun divisor(degree: Int): IntArray {
    val r = IntArray(degree).also { it[degree - 1] = 1 }
    var root = 1
    repeat(degree) {
        for (j in r.indices) r[j] = times(r[j], root) xor if (j + 1 < degree) r[j + 1] else 0
        root = times(root, 2)
    }
    return r
}

private fun remainder(data: IntArray, divisor: IntArray): IntArray {
    val r = IntArray(divisor.size)
    data.forEach { b ->
        val f = b xor r[0]
        r.copyInto(r, 0, 1)
        r[r.size - 1] = 0
        for (i in r.indices) r[i] = r[i] xor times(divisor[i], f)
    }
    return r
}

private class QrGrid(private val version: Int) {
    private val size = version * 4 + 17
    val dark = Array(size) { BooleanArray(size) }
    private val fixed = Array(size) { BooleanArray(size) }

    private fun set(x: Int, y: Int, on: Boolean) { dark[y][x] = on; fixed[y][x] = true }

    fun fill(code: IntArray, mask: Int) {
        for (i in 0 until size) { set(6, i, i % 2 == 0); set(i, 6, i % 2 == 0) }
        finder(3, 3); finder(size - 4, 3); finder(3, size - 4)
        val align = if (version == 1) intArrayOf() else if (version < 7) intArrayOf(6, size - 7) else intArrayOf(6, (size - 1) / 2, size - 7)
        align.forEachIndexed { i, x -> align.forEachIndexed { j, y -> if (!(i == 0 && j == 0 || i == 0 && j == align.lastIndex || i == align.lastIndex && j == 0)) for (dy in -2..2) for (dx in -2..2) set(x + dx, y + dy, maxOf(kotlin.math.abs(dx), kotlin.math.abs(dy)) != 1) } }
        format(mask)
        if (version >= 7) {
            var rem = version
            repeat(12) { rem = rem shl 1 xor (rem ushr 11) * 0x1F25 }
            val bits = version shl 12 or rem
            for (i in 0..17) { val on = bits ushr i and 1 == 1; set(size - 11 + i % 3, i / 3, on); set(i / 3, size - 11 + i % 3, on) }
        }
        var i = 0
        var right = size - 1
        while (right >= 1) {
            if (right == 6) right = 5
            for (v in 0 until size) for (j in 0..1) {
                val x = right - j
                val y = if (right + 1 and 2 == 0) size - 1 - v else v
                if (!fixed[y][x] && i < code.size * 8) { dark[y][x] = code[i ushr 3] ushr (7 - (i and 7)) and 1 == 1; i++ }
            }
            right -= 2
        }
        for (y in 0 until size) for (x in 0 until size) if (!fixed[y][x] && masked(mask, x, y)) dark[y][x] = !dark[y][x]
    }

    private fun finder(cx: Int, cy: Int) {
        for (dy in -4..4) for (dx in -4..4) {
            val x = cx + dx
            val y = cy + dy
            val far = maxOf(kotlin.math.abs(dx), kotlin.math.abs(dy))
            if (x in 0 until size && y in 0 until size) set(x, y, far != 2 && far != 4)
        }
    }

    private fun format(mask: Int) {
        // level M is 00, so the five bits are the mask alone
        var rem = mask
        repeat(10) { rem = rem shl 1 xor (rem ushr 9) * 0x537 }
        val bits = (mask shl 10 or rem) xor 0x5412
        fun bit(i: Int) = bits ushr i and 1 == 1
        for (i in 0..5) set(8, i, bit(i))
        set(8, 7, bit(6)); set(8, 8, bit(7)); set(7, 8, bit(8))
        for (i in 9..14) set(14 - i, 8, bit(i))
        for (i in 0..7) set(size - 1 - i, 8, bit(i))
        for (i in 8..14) set(8, size - 15 + i, bit(i))
        set(8, size - 8, true)
    }

    private fun masked(m: Int, x: Int, y: Int) = when (m) {
        0 -> (x + y) % 2
        1 -> y % 2
        2 -> x % 3
        3 -> (x + y) % 3
        4 -> (x / 3 + y / 2) % 2
        5 -> x * y % 2 + x * y % 3
        6 -> (x * y % 2 + x * y % 3) % 2
        else -> ((x + y) % 2 + x * y % 3) % 2
    } == 0

    /** how hard the picture is to read: long runs, blocks, shapes like a finder, too much of one colour */
    fun penalty(): Int {
        var sum = 0
        val nose = listOf(listOf(1, 0, 1, 1, 1, 0, 1, 0, 0, 0, 0), listOf(0, 0, 0, 0, 1, 0, 1, 1, 1, 0, 1)).map { p -> p.map { it == 1 } }
        for (turn in 0..1) for (a in 0 until size) {
            fun at(b: Int) = if (turn == 0) dark[a][b] else dark[b][a]
            var run = 1
            for (b in 1..size) if (b < size && at(b) == at(b - 1)) run++ else { if (run >= 5) sum += run - 2; run = 1 }
            for (b in 0..size - 11) if (nose.any { p -> p.indices.all { at(b + it) == p[it] } }) sum += 40
        }
        for (y in 0 until size - 1) for (x in 0 until size - 1) if (dark[y][x] == dark[y][x + 1] && dark[y][x] == dark[y + 1][x] && dark[y][x] == dark[y + 1][x + 1]) sum += 3
        val share = dark.sumOf { r -> r.count { it } } * 100 / (size * size)
        return sum + kotlin.math.abs(share - 50) / 5 * 10
    }
}
