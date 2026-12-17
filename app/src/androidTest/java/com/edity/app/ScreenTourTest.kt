package com.edity.app

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Rect
import android.net.Uri
import android.os.SystemClock
import android.view.accessibility.AccessibilityNodeInfo
import androidx.test.platform.app.InstrumentationRegistry
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/**
 * Opens the app's screens by their addresses, keeps a picture of each and a list of what a finger or TalkBack meets on it. It runs only when asked:
 *
 *     adb push plan.json /data/local/tmp/tour.json
 *     adb shell am instrument -w -e class com.edity.app.ScreenTourTest -e tour /data/local/tmp/tour.json com.edity.app.test/androidx.test.runner.AndroidJUnitRunner
 *
 * The plan: {"tag": "a33", "stops": [{"name": "home", "path": "", "wait": 2200, "scrolls": 0}]}. The account is the one the app is signed in with.
 * Pictures and seen-<tag>.json land in the app's cache, folder "tour".
 */
class ScreenTourTest {
    private val run = InstrumentationRegistry.getInstrumentation()
    private val ui = run.uiAutomation
    private val context = run.targetContext

    @Test fun tour() {
        val file = InstrumentationRegistry.getArguments().getString("tour")
        assumeTrue(file != null)
        ui.serviceInfo = ui.serviceInfo.apply { flags = flags or AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS or AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS }
        val plan = JSONObject(shell("cat $file"))
        val tag = plan.getString("tag")
        // connecting a test turns the screen back upright, so a tour on its side has to ask for it here
        if (plan.optBoolean("side")) { ui.setRotation(android.app.UiAutomation.ROTATION_FREEZE_90); SystemClock.sleep(1500) }
        val out = File(context.cacheDir, "tour").apply { mkdirs() }
        val seen = JSONArray()
        val stops = plan.getJSONArray("stops")
        for (i in 0 until stops.length()) {
            val stop = stops.getJSONObject(i)
            val name = stop.getString("name")
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("edity://" + stop.getString("path"))).setClass(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            SystemClock.sleep(stop.optLong("wait", 2200))
            for (s in 0..stop.optInt("scrolls")) {
                if (s > 0) {
                    val m = context.resources.displayMetrics
                    shell("input swipe ${m.widthPixels / 2} ${m.heightPixels * 7 / 10} ${m.widthPixels / 2} ${m.heightPixels * 3 / 10} 450")
                    SystemClock.sleep(900)
                }
                val shot = if (s == 0) "$name-$tag" else "$name-$tag-s$s"
                ui.takeScreenshot()?.let { b -> File(out, "$shot.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }; b.recycle() }
                val found = JSONArray()
                // setting it again drops what the last screen left in the cache
                ui.serviceInfo = ui.serviceInfo
                ui.rootInActiveWindow?.let { walk(it, found, null) }
                seen.put(JSONObject().put("name", shot).put("density", context.resources.displayMetrics.density.toDouble()).put("found", found))
            }
        }
        File(out, "seen-$tag.json").writeText(seen.toString())
    }

    private fun shell(command: String) = android.os.ParcelFileDescriptor.AutoCloseInputStream(ui.executeShellCommand(command)).use { it.readBytes().decodeToString() }

    /** every node that says something or takes a touch; [inside] is the index of the nearest one above it that takes a touch */
    private fun walk(node: AccessibilityNodeInfo, found: JSONArray, inside: Int?) {
        val takes = node.isClickable || node.isLongClickable || node.isEditable || node.isCheckable
        val words = listOfNotNull(node.text, node.contentDescription, if (android.os.Build.VERSION.SDK_INT >= 30) node.stateDescription else null).joinToString(" | ")
        var above = inside
        if (takes || words.isNotBlank()) {
            val r = Rect().also(node::getBoundsInScreen)
            if (takes) above = found.length()
            found.put(
                JSONObject().put("words", words).put("kind", node.className?.toString()?.substringAfterLast('.') ?: "").put("takes", takes).put("on", node.isEnabled)
                    .put("role", node.extras.getCharSequence("AccessibilityNodeInfo.roleDescription")?.toString() ?: "").put("heading", android.os.Build.VERSION.SDK_INT >= 28 && node.isHeading).put("picked", node.isSelected || node.isChecked)
                    .put("seen", node.isVisibleToUser).put("x", r.left).put("y", r.top).put("w", r.width()).put("h", r.height()).put("inside", inside ?: -1),
            )
        }
        for (i in 0 until node.childCount) node.getChild(i)?.let { walk(it, found, above) }
    }
}
