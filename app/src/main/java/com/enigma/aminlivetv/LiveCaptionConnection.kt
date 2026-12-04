package com.enigma.aminlivetv

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONObject
import java.net.URI
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import java.security.cert.X509Certificate
import java.util.concurrent.Executors
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.net.ssl.HttpsURLConnection
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager

internal data class CaptionEndpoint(val address: String, val pin: String, val token: String = "") {
    init {
        val uri = URI(address)
        require(uri.scheme == "https" && !uri.host.isNullOrBlank() && uri.rawUserInfo == null &&
            uri.rawQuery == null && uri.rawFragment == null && uri.rawPath.orEmpty() in setOf("", "/"))
        require(pin.matches(Regex("[a-f0-9]{64}")) && (token.isEmpty() || token.matches(Regex("[A-Za-z0-9_-]{32,128}"))))
    }
}

/** Only this client trusts the owner-verified certificate pin. Media3/system trust remain unchanged. */
internal class CaptionHttp(private val endpoint: CaptionEndpoint) : AutoCloseable {
    @Volatile private var closed = false
    @Volatile private var active: HttpsURLConnection? = null
    private val ssl = SSLContext.getInstance("TLS").apply {
        init(null, arrayOf<TrustManager>(object : X509TrustManager {
            override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
            override fun checkClientTrusted(chain: Array<X509Certificate>, authType: String) = error("Not a server")
            override fun checkServerTrusted(chain: Array<X509Certificate>, authType: String) {
                require(chain.isNotEmpty())
                chain[0].checkValidity()
                val actual = MessageDigest.getInstance("SHA-256").digest(chain[0].encoded)
                val expected = endpoint.pin.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
                require(MessageDigest.isEqual(actual, expected)) { "Certificate changed; pair again" }
            }
        }), SecureRandom())
    }

    fun request(path: String, body: JSONObject? = null): JSONObject {
        check(!closed && path.startsWith("/v1/") && path.length <= 350)
        val connection = URI(endpoint.address.trimEnd('/') + path).toURL().openConnection() as HttpsURLConnection
        active = connection
        try {
            connection.sslSocketFactory = ssl.socketFactory
            // Exact leaf certificate pin replaces public-CA hostname validation for this local endpoint.
            connection.hostnameVerifier = javax.net.ssl.HostnameVerifier { _, _ -> true }
            connection.instanceFollowRedirects = false
            connection.connectTimeout = 4000
            connection.readTimeout = 5000
            connection.setRequestProperty("Accept", "application/json")
            if (endpoint.token.isNotEmpty()) connection.setRequestProperty("Authorization", "Bearer ${endpoint.token}")
            if (body != null) {
                connection.requestMethod = "POST"
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/json")
                val bytes = body.toString().toByteArray(Charsets.UTF_8)
                connection.setFixedLengthStreamingMode(bytes.size)
                connection.outputStream.use { it.write(bytes) }
            }
            check(!closed && connection.responseCode == 200) { "Caption service unavailable" }
            val bytes = connection.inputStream.use { it.readLimited(32_768) }
            return JSONObject(String(bytes, Charsets.UTF_8))
        } finally { connection.disconnect(); active = null }
    }

    override fun close() { closed = true; active?.disconnect() }
}

internal class CaptionSettings(context: Context) {
    private val preferences = context.getSharedPreferences("live-caption-service", Context.MODE_PRIVATE)
    private fun key(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").apply {
            init(KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true).build())
        }.generateKey()
    }
    fun load(): CaptionEndpoint? = runCatching {
        val value = preferences.getString("encrypted", null) ?: return null
        val parts = value.split(':')
        require(parts.size == 2)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, Base64.decode(parts[0], Base64.NO_WRAP)))
        val json = JSONObject(String(cipher.doFinal(Base64.decode(parts[1], Base64.NO_WRAP)), Charsets.UTF_8))
        CaptionEndpoint(json.getString("address"), json.getString("pin"), json.getString("token"))
    }.getOrNull()
    fun save(endpoint: CaptionEndpoint) {
        require(endpoint.token.isNotBlank())
        val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.ENCRYPT_MODE, key()) }
        val bytes = JSONObject().put("address", endpoint.address).put("pin", endpoint.pin).put("token", endpoint.token)
            .toString().toByteArray(Charsets.UTF_8)
        val data = Base64.encodeToString(cipher.doFinal(bytes), Base64.NO_WRAP)
        preferences.edit().putString("encrypted", Base64.encodeToString(cipher.iv, Base64.NO_WRAP) + ":" + data).apply()
    }
    fun clear() { preferences.edit().clear().apply() }
    private companion object { const val ALIAS = "amin-live-caption-service-v1" }
}

internal class LiveCaptionSession(
    endpoint: CaptionEndpoint, channel: String, source: String,
    private val clock: () -> CaptionClock, private val render: (String?, String, Boolean) -> Unit
) : AutoCloseable {
    private val handler = Handler(Looper.getMainLooper())
    private val executor = Executors.newSingleThreadExecutor()
    private val http = CaptionHttp(endpoint)
    private val timeline = LiveCaptionTimeline(channel, source)
    internal var renderEvidence: JSONObject? = null; private set
    private var measuredCue = ""
    private var responseServerMs = 0L
    private var responseElapsed = 0L
    private var pollRtt = 0L
    @Volatile private var closed = false
    @Volatile private var epoch = ""
    @Volatile private var cursor = 0L
    private val tick = object : Runnable {
        override fun run() {
            if (closed) return
            val snapshot = clock()
            if (snapshot.channel != channel || snapshot.source != source) {
                closed = true; http.close(); executor.shutdownNow(); timeline.clear()
                render(null, "source_changed", false)
                return
            }
            val now = SystemClock.elapsedRealtime()
            val cue = timeline.current(snapshot, now)
            val key = timeline.epoch + ":" + cue?.seq
            if (cue != null && measuredCue != key) {
                measuredCue = key
                renderEvidence = JSONObject().put("contentToProducedMs", cue.produced - cue.start)
                    .put("estimatedContentToDisplayMs", responseServerMs + now - responseElapsed - cue.start)
                    .put("programmeAlignmentMs", snapshot.mediaMs!! - cue.start).put("pollRoundTripMs", pollRtt)
                    .put("event", key)
            }
            val state = if (snapshot.source != source) "unavailable" else if (snapshot.mediaMs == null) "no_clock" else timeline.state
            render(cue?.text, state, timeline.testMedia)
            handler.postDelayed(this, 100)
        }
    }
    init {
        require(channel in liveCaptionChannels && source.matches(Regex("[a-f0-9]{64}")))
        handler.post(tick)
        executor.execute {
            var delay = 1000L
            while (!closed && !Thread.currentThread().isInterrupted) {
                try {
                    val before = SystemClock.elapsedRealtime()
                    val response = http.request("/v1/captions?channel=$channel&epoch=$epoch&after=$cursor")
                    val received = SystemClock.elapsedRealtime()
                    handler.post {
                        if (!closed) {
                            runCatching {
                                timeline.accept(response, received)
                                responseServerMs = response.getLong("serverMs"); responseElapsed = received; pollRtt = received - before
                            }
                                .onFailure { timeline.clear() }
                            epoch = timeline.epoch; cursor = timeline.cursor
                        }
                    }
                    delay = 1000L
                } catch (_: Exception) {
                    if (!closed) handler.post { if (!closed) timeline.clear() }
                    delay = (delay * 2).coerceAtMost(8000)
                }
                try { Thread.sleep(delay) } catch (_: InterruptedException) { break }
            }
        }
    }
    override fun close() {
        closed = true; http.close(); executor.shutdownNow(); handler.removeCallbacksAndMessages(null)
        timeline.clear("off"); render(null, "off", false)
    }
}
