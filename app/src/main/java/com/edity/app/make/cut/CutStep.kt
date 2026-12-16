package com.edity.app.make.cut

import com.edity.app.core.Waiting
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min

/** A stage of a cut as it is reported while it runs. Weights are the website's */
enum class Stage(internal val weight: Float) { Signals(5f), Style(18f), Refine(8f), Analyze(34f), Clarify(10f), Plan(14f), Review(12f), Apply(4f), Revise(60f) }

enum class StepState { Waiting, Running, Done }

/** [part] is how much of it is done, when that can be counted */
data class CutStep(val stage: Stage, val state: StepState = StepState.Waiting, val part: Float? = null) {
    internal val share get() = when (state) {
        StepState.Waiting -> 0f
        StepState.Done -> 1f
        StepState.Running -> if (part == null) 0.35f else 0.1f + 0.9f * part
    }
}

internal fun List<CutStep>.done(): Float = sumOf { (it.stage.weight * it.share).toDouble() }.toFloat() / sumOf { it.stage.weight.toDouble() }.toFloat().coerceAtLeast(1f)

/** a line a person reads while waiting: what is really being done, several stages to a line */
data class CutLine(val text: String, val state: StepState)

internal fun linesOf(steps: List<CutStep>, rendering: Boolean): List<CutLine> {
    fun line(text: String, vararg of: Stage): CutLine? {
        val mine = steps.filter { it.stage in of }
        if (mine.isEmpty()) return null
        return CutLine(text, if (mine.all { it.state == StepState.Done }) StepState.Done else if (mine.any { it.state != StepState.Waiting }) StepState.Running else StepState.Waiting)
    }
    val building = rendering || steps.any { it.stage == Stage.Apply && it.state != StepState.Waiting }
    return listOfNotNull(
        line("ฟังเสียง หาช่วงเงียบ", Stage.Signals),
        line("อ่านสไตล์จากคลิปตัวอย่าง", Stage.Style),
        line("ดูคลิปทีละช่วง ถอดเสียงพูด", Stage.Refine, Stage.Analyze),
        line("วางแผนการตัดต่อ", Stage.Clarify, Stage.Plan),
        line("ตรวจงาน เช็กคำต้องห้าม", Stage.Review),
        line("อ่านคำขอ หาจุดที่ต้องแก้", Stage.Revise),
        CutLine("ประกอบคลิป สร้างไฟล์วิดีโอ", if (building) StepState.Running else StepState.Waiting),
    )
}

/** Progress arrives in jumps. Shown, it eases to the real value, never steps back, and stays short of the end until the clip is there */
internal class EasedProgress {
    var shown = 0.0
        private set
    private var last = System.nanoTime()

    fun tick(real: Float, moving: Boolean) {
        val now = System.nanoTime()
        val dt = ((now - last) / 1e9).coerceIn(0.0, 5.0)
        last = now
        if (!moving) return
        val target = real.toDouble().coerceIn(0.0, 0.99)
        val ceiling = min(0.97, target + 0.18)
        val v = when {
            target > shown -> shown + (target - shown) * (1 - exp(-dt / 1.2)) + 0.005 * dt
            ceiling > shown -> shown + (ceiling - shown) * (1 - exp(-dt / 50))
            else -> shown
        }
        shown = min(0.99, max(shown, v))
    }
}
