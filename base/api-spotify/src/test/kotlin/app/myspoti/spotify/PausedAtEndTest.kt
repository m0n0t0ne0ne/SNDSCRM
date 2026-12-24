package app.myspoti.spotify

import app.myspoti.spotify.bridge.AdBlock
import app.myspoti.spotify.bridge.Bridge
import app.myspoti.spotify.bridge.BridgeHost
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.util.concurrent.CopyOnWriteArrayList

/** A song found paused at its end when the app opens stays paused; one that stops there after playing goes on. */
class PausedAtEndTest {
    private class FakeHost : BridgeHost {
        override val messages = MutableSharedFlow<String>(extraBufferCapacity = 64)
        /** Every call the player made: method to its arguments (json text). */
        val calls = CopyOnWriteArrayList<Pair<String, String>>()
        override suspend fun evaluate(script: String) {
            val m = Regex("""Myspoti\.call\((\d+), "([^"]+)", (.*)\)\.catch""", RegexOption.DOT_MATCHES_ALL).find(script) ?: return
            calls += m.groupValues[2] to m.groupValues[3]
            // The page's media element: this phone the active device, or another one.
            if (m.groupValues[2] in refused) {
                messages.emit("""{"type":"result","id":${m.groupValues[1]},"ok":false,"error":"refused"}""")
                return
            }
            val value = if (m.groupValues[2] == "media.state") """{"paused":$mediaPaused,"muted":false,"level":1,"own":1,"time":0,"active":$mediaActive}""" else "null"
            messages.emit("""{"type":"result","id":${m.groupValues[1]},"ok":true,"value":$value}""")
        }
        suspend fun post(json: String) = messages.emit(json)
        val refused = CopyOnWriteArrayList<String>()
        @Volatile var mediaActive = true
        @Volatile var mediaPaused = false
    }

    private lateinit var scope: CoroutineScope
    private lateinit var host: FakeHost
    private lateinit var bridge: Bridge
    private lateinit var player: SpotifyPlayer

    @BeforeEach fun up() {
        AdBlock.ahead.value = null
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        host = FakeHost()
        bridge = Bridge(host, scope)
        player = SpotifyPlayer(bridge, scope)
        // A message posted before the bridge listens is lost (a slow CI machine): wait for it.
        waitFor("bridge listening") { host.messages.subscriptionCount.value > 0 }
    }

    @AfterEach fun down() {
        AdBlock.ahead.value = null
        scope.cancel()
    }

    private fun track(name: String) =
        """{"kind":"track","uri":"spotify:track:$name","uid":"u$name","name":"$name","durationMs":200000}"""

    private fun state(paused: Boolean, positionMs: Long) =
        """{"type":"state","state":{"track":${track("A")},"contextUri":"spotify:playlist:C","next":${track("B")},"isPaused":$paused,"isBuffering":false,
            |"repeat":0,"positionMs":$positionMs,"timestamp":${System.currentTimeMillis()},"restrictions":{}}}""".trimMargin()

    private fun waitFor(what: String, ms: Long = 4_000, cond: () -> Boolean) = runBlocking {
        val end = System.currentTimeMillis() + ms
        while (!cond()) {
            check(System.currentTimeMillis() < end) { "timed out: $what" }
            delay(20)
        }
    }

    private fun moves() = host.calls.map { it.first }.filter { it == "queue.skipTo" || it == "player.play" || it == "player.resume" }

    @Test fun `opening the app starts nothing, a song that played and stops at its end goes on`() = runBlocking {
        host.mediaPaused = true
        host.post("""{"type":"ready"}""")
        waitFor("ready") { bridge.ready.value }
        host.post(state(paused = true, positionMs = 199_900))
        waitFor("A") { player.state.value?.item?.uri == "spotify:track:A" }
        // Longer than a look of the watcher and its wait together.
        delay(SpotifyPlayer.STUCK_MS + 6_000)
        assertEquals(emptyList<String>(), moves())

        host.post(state(paused = false, positionMs = 199_000))
        waitFor("playing") { player.state.value?.isPaused == false }
        host.post(state(paused = true, positionMs = 199_900))
        waitFor("on to B", SpotifyPlayer.STUCK_MS + 8_000) { moves().isNotEmpty() }
    }
}
