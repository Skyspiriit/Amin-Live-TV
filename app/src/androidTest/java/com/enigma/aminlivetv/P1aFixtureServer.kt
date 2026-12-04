package com.enigma.aminlivetv

import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors

/** Loopback-only test server. No external dependencies or changes to the device's network settings. */
internal class P1aFixtureServer(private val media: ByteArray) : AutoCloseable {
    private val socket = ServerSocket(0, 4, InetAddress.getByName("127.0.0.1"))
    private val worker = Executors.newFixedThreadPool(3)
    private val counts = ConcurrentHashMap<String, Int>()
    @Volatile var recovered = false
    val base = "http://127.0.0.1:${socket.localPort}"
    init {
        Thread({
            while (!socket.isClosed) {
                val client = runCatching { socket.accept() }.getOrNull() ?: break
                worker.execute { runCatching { client.use(::serve) } }
            }
        }, "P1A-loopback-fixture").apply { isDaemon = true; start() }
    }
    fun requests(path: String) = counts[path] ?: 0
    private fun serve(client: Socket) {
        client.soTimeout = 3000
        val reader = client.getInputStream().bufferedReader(Charsets.US_ASCII)
        val request = reader.readLine() ?: return
        val path = request.split(' ').getOrNull(1)?.substringBefore('?') ?: return
        counts.compute(path) { _, n -> (n ?: 0) + 1 }
        val headers = mutableMapOf<String, String>()
        var size = request.length
        while (true) {
            val line = reader.readLine() ?: return
            size += line.length
            require(size < 8192)
            if (line.isEmpty()) break
            val split = line.indexOf(':')
            if (split > 0) headers[line.substring(0,split).lowercase()] = line.substring(split+1).trim()
        }
        val output = client.getOutputStream()
        val good = path == "/ok.mp4" || path == "/recovery.mp4" && recovered
        if (!good) { output.write("HTTP/1.1 404 Not Found\r\nContent-Length: 0\r\nConnection: close\r\n\r\n".toByteArray());return }
        val range = Regex("bytes=(\\d+)-(\\d*)").find(headers["range"].orEmpty())
        val start = range?.groupValues?.get(1)?.toIntOrNull() ?: 0
        val end = (range?.groupValues?.get(2)?.toIntOrNull() ?: media.lastIndex).coerceAtMost(media.lastIndex)
        if (start !in media.indices || end < start) {output.write("HTTP/1.1 416 Range Not Satisfiable\r\nContent-Length: 0\r\n\r\n".toByteArray());return}
        val status = if (range == null) "200 OK" else "206 Partial Content"
        val contentRange = if (range == null) "" else "Content-Range: bytes $start-$end/${media.size}\r\n"
        output.write(("HTTP/1.1 $status\r\nContent-Type: video/mp4\r\nContent-Length: ${end-start+1}\r\nAccept-Ranges: bytes\r\n$contentRange"+"Connection: close\r\n\r\n").toByteArray())
        output.write(media,start,end-start+1)
        output.flush()
    }
    override fun close() { socket.close(); worker.shutdownNow() }
}
