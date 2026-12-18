package com.edity.app.design

import com.edity.app.core.Core
import kotlinx.coroutines.launch

/**
 * What was taken away and can still come back. To each [Offer] exactly one thing happens: it comes back, or it goes
 * for good. Only one waits at a time; the next one sends the one before it on its way.
 */
internal class UndoLine {
    /** [place] is the screen it was taken away on */
    class Offer(val place: Any?, val back: () -> Unit, val forGood: () -> Unit)

    var waiting: Offer? = null
        private set

    fun offer(o: Offer) {
        settle()
        waiting = o
    }

    fun takeBack(o: Offer) {
        if (waiting !== o) return
        waiting = null
        o.back()
    }

    fun settle() {
        val o = waiting ?: return
        waiting = null
        o.forGood()
    }

    /** somebody is on screen [place] now: what was taken away elsewhere is not offered any more */
    fun at(place: Any?) { if (waiting != null && waiting?.place != place) settle() }
}

/**
 * Takes something away at once and tells the server later. It can come back for five seconds ("เลิกทำ"), and only as
 * long as the person stays on the screen and in the app; then [offer]'s `forGood` runs. Hide the thing before calling.
 * From a screen use `nav.offerUndo`, which knows the place. For what is lost for good there is [HoldButton].
 */
object Undo {
    private val line = UndoLine()
    private var toast: Toasts.Message? = null

    fun offer(said: String, place: Any?, back: () -> Unit, forGood: suspend () -> Unit) {
        val o = UndoLine.Offer(place, back) { Core.scope.launch { forGood() } }
        line.offer(o)
        toast = Toasts.Message(said, "เลิกทำ", { line.takeBack(o) }) { if (line.waiting === o) line.settle() }.also(Toasts::put)
    }

    /** sends what waits on its way now */
    fun settle() {
        line.settle()
        toast?.let(Toasts::leave)
        toast = null
    }

    internal fun at(place: Any?) {
        line.at(place)
        if (line.waiting == null) toast?.let { toast = null; Toasts.leave(it) }
    }
}
