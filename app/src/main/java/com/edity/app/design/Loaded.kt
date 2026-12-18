package com.edity.app.design

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import com.edity.app.core.state.Loadable

/** asks the person to sign in; the shell sets it */
val LocalSignIn = staticCompositionLocalOf { {} }

/** what went wrong with [of], and the one thing to do about it */
@Composable
private fun Failed(of: Loadable<*>) {
    val e = of.error ?: return
    if (e.needsSignIn) EmptyState("เข้าสู่ระบบก่อน", text = e.message, action = "เข้าสู่ระบบ", onAction = LocalSignIn.current)
    else ErrorState(e.message, { of.reload() })
}

/** Draws the state [of] is in: its skeleton, an error with "ลองใหม่", or the [content]. Old data stays on screen while it loads again */
@Composable
fun <T : Any> Loaded(of: Loadable<T>, modifier: Modifier = Modifier, skeleton: @Composable () -> Unit = { SkeletonRows(3) }, content: @Composable (T) -> Unit) {
    val data = of.data
    val error = of.error
    Column(modifier) {
        when {
            data != null -> content(data)
            error != null && !of.loading -> Failed(of)
            else -> skeleton()
        }
    }
}

/** the same inside a [Page]: the list's items come from [content] */
fun <T : Any> LazyListScope.loaded(of: Loadable<T>, skeleton: @Composable () -> Unit = { EdityCard { SkeletonRows(3) } }, content: LazyListScope.(T) -> Unit) {
    val data = of.data
    val error = of.error
    when {
        data != null -> content(data)
        error != null && !of.loading -> item { EdityCard { Failed(of) } }
        else -> item { skeleton() }
    }
}
