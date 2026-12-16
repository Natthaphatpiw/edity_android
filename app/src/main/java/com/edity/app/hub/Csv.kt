package com.edity.app.hub

import com.edity.app.core.upload.text
import com.edity.app.shared.shareFile
import java.io.File

/** a text a spreadsheet keeps as text: an id of 13 digits would turn into 1.1E+12 */
class PlainDigits(val text: String)

fun csvFile(name: String, head: List<String>, rows: List<List<Any?>>): File = csvFile(name, listOf(head) + rows)

/** A table as a file a spreadsheet opens. A cell is a text, a number, [PlainDigits] or null */
fun csvFile(name: String, rows: List<List<Any?>>): File {
    fun cell(v: Any?): String = when (v) {
        null -> ""
        is PlainDigits -> if (v.text.length == 13 && v.text.all(Char::isDigit)) "\"=\"\"${v.text}\"\"\"" else cell(v.text)
        is Double -> if (v % 1.0 == 0.0) v.toLong().toString() else v.toString()
        else -> {
            var s = v.toString()
            // no formula can start a cell
            if (s.isNotEmpty() && s[0] in "=+-@\t\r") s = "'$s"
            if (s.any { it in "\",\r\n" }) "\"" + s.replace("\"", "\"\"") + "\"" else s
        }
    }
    // the mark at the start lets Excel read Thai
    return shareFile(name).apply { writeText("\uFEFF" + rows.joinToString("\r\n") { r -> r.joinToString(",", transform = ::cell) }) }
}
