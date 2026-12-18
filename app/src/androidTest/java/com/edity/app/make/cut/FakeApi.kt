package com.edity.app.make.cut

import java.io.InputStream
import java.io.OutputStream
import java.net.InetAddress
import java.net.ServerSocket
import kotlin.concurrent.thread

/**
 * A small server on the phone itself that stands in for the API. It needs a debug build made with `-Pedity.host=localhost` and no
 * `adb reverse` of port 8787.
 */
internal class FakeApi(private val answer: (Call) -> Pair<Int, String>) {
    class Call(val method: String, val path: String, val headers: Map<String, String>, val body: String)

    private val socket = ServerSocket(8787, 50, InetAddress.getByName("localhost"))

    init {
        thread(isDaemon = true) {
            while (!socket.isClosed) {
                val s = runCatching { socket.accept() }.getOrNull() ?: break
                thread(isDaemon = true) { s.use { runCatching { serve(it.getInputStream().buffered(), it.getOutputStream()) } } }
            }
        }
    }

    private fun serve(input: InputStream, out: OutputStream) {
        fun line() = buildString { while (true) { val c = input.read(); if (c < 0 || c == '\n'.code) break; if (c != '\r'.code) append(c.toChar()) } }
        val (method, path) = line().split(" ")
        val headers = generateSequence { line().ifEmpty { null } }.associate { it.substringBefore(':').lowercase() to it.substringAfter(':').trim() }
        val length = headers["content-length"]?.toInt() ?: 0
        val body = ByteArray(length).also { var n = 0; while (n < length) n += input.read(it, n, length - n) }.decodeToString()
        val (status, text) = answer(Call(method, path.substringBefore('?'), headers, body))
        out.write("HTTP/1.1 $status X\r\nContent-Type: application/json\r\nContent-Length: ${text.toByteArray().size}\r\nConnection: close\r\n\r\n$text".toByteArray())
        out.flush()
    }

    fun close() = socket.close()
}
