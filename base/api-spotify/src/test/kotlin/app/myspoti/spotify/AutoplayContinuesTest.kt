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
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.util.concurrent.CopyOnWriteArrayList

/** Similar songs after a list ends: never the list again from its first song. */
class AutoplayContinuesTest {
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

    private fun track(name: String, ms: Long = 200_000, provider: String? = null) =
        """{"kind":"track","uri":"spotify:track:$name","uid":"u$name","name":"$name","durationMs":$ms${provider?.let { ""","provider":"$it"""" }.orEmpty()}}"""

    private fun state(item: String, next: String? = null, repeat: Int = 0, positionMs: Long = 0, buffering: Boolean = false) =
        """{"type":"state","state":{"track":$item,"contextUri":"spotify:playlist:C","next":${next ?: "null"},"isPaused":false,"isBuffering":$buffering,
            |"repeat":$repeat,"positionMs":$positionMs,"timestamp":${System.currentTimeMillis()},"restrictions":{}}}""".trimMargin()

    private fun waitFor(what: String, ms: Long = 4_000, cond: () -> Boolean) = runBlocking {
        val end = System.currentTimeMillis() + ms
        while (!cond()) {
            check(System.currentTimeMillis() < end) { "timed out: $what" }
            delay(20)
        }
    }

    private fun plays() = host.calls.filter { it.first == "player.play" }.map { it.second }
    private fun called(method: String) = host.calls.count { it.first == method }

    private fun auto(name: String, ms: Long = 200_000) = track(name, ms, "autoplay")
    private fun listSong(name: String) = track(name, provider = "context")

    private suspend fun ready() {
        player.radioOf = { "spotify:playlist:radio" }
        host.post("""{"type":"ready"}""")
        waitFor("ready") { bridge.ready.value }
    }
    private suspend fun shows(name: String, json: String) {
        host.post(json)
        waitFor(name) { player.state.value?.item?.uri == "spotify:track:$name" }
    }

    @Test fun `the play before an ad plays a similar song alone, not in the list`() = runBlocking {
        ready()
        host.refused += "queue.skipTo"
        shows("X", state(auto("X", ms = 1_500), auto("Y")))
        AdBlock.ahead.value = AdBlock.AdAhead("uX", "spotify:track:X", "spotify:track:Y")
        waitFor("Y played") { plays().isNotEmpty() }
        assertEquals("""{"contextUri":"spotify:track:Y"}""", plays().first())
    }

    @Test fun `the play before an ad within the list stays in the list`() = runBlocking {
        ready()
        shows("A", state(track("A", ms = 1_500, provider = "context"), listSong("B")))
        AdBlock.ahead.value = AdBlock.AdAhead("uA", "spotify:track:A", "spotify:track:B")
        waitFor("B played") { plays().isNotEmpty() }
        assertTrue("\"contextUri\":\"spotify:playlist:C\"" in plays().first() && "spotify:track:B" in plays().first(), "${plays()}")
    }

    @Test fun `Next with an ad due plays a similar song alone`() = runBlocking {
        ready()
        shows("X", state(auto("X"), auto("Y")))
        AdBlock.ahead.value = AdBlock.AdAhead("uX", "spotify:track:X", "spotify:track:Y")
        player.next()
        assertEquals("""{"contextUri":"spotify:track:Y"}""", plays().first())
    }

    @Test fun `similar songs run out and the list starts over - the song radio plays`() = runBlocking {
        ready()
        shows("X", state(auto("X"), positionMs = 199_000))
        shows("A", state(listSong("A"), listSong("B")))
        waitFor("radio") { plays().isNotEmpty() }
        assertEquals("""{"contextUri":"spotify:playlist:radio","index":1}""", plays().single())
    }

    @Test fun `similar songs the page did not mark are known by their row ids`() = runBlocking {
        fun row(name: String, idLength: Int) = track(name, provider = "context").replace("\"uid\":\"u$name\"", "\"uid\":\"${name.padEnd(idLength, '0')}\"")
        ready()
        shows("A", state(row("A", 16), row("X", 80)))
        assertEquals("autoplay", player.state.value?.next?.provider)
        shows("X", state(row("X", 80), positionMs = 199_000))
        shows("A", state(row("A", 16), row("B", 16)))
        waitFor("radio") { plays().isNotEmpty() }
        assertEquals("""{"contextUri":"spotify:playlist:radio","index":1}""", plays().single())
    }

    @Test fun `a made-for-you list with long row ids is its own`() = runBlocking {
        fun row(name: String) = track(name, provider = "context").replace("\"uid\":\"u$name\"", "\"uid\":\"${name.padEnd(80, '0')}\"")
        ready()
        shows("A", state(row("A"), row("B")))
        assertEquals("context", player.state.value?.next?.provider)
        assertEquals("context", player.state.value?.item?.provider)
    }

    @Test fun `no radio - the last similar song plays alone and Spotify goes on from it`() = runBlocking {
        ready()
        player.radioOf = { error("offline") }
        shows("X", state(auto("X"), positionMs = 199_000))
        shows("A", state(listSong("A")))
        waitFor("X alone") { plays().isNotEmpty() }
        assertEquals("""{"contextUri":"spotify:track:X"}""", plays().single())
    }

    @Test fun `a song of the list picked or gone back to during the similar songs stays`() = runBlocking {
        ready()
        shows("X", state(auto("X"), positionMs = 199_000))
        player.play("spotify:playlist:C", trackUri = "spotify:track:A")
        shows("A", state(listSong("A"), listSong("B")))
        shows("X", state(auto("X"), positionMs = 1_000))
        player.previous()
        shows("B", state(listSong("B")))
        delay(400)
        assertEquals(1, plays().size, "the pick only: ${plays()}")
        assertTrue("spotify:track:A" in plays().single())
    }

    @Test fun `the list going on, its similar songs, a queued song and repeat all are left alone`() = runBlocking {
        ready()
        shows("A", state(listSong("A"), positionMs = 199_000))
        shows("B", state(listSong("B"), positionMs = 199_000))
        shows("X", state(auto("X"), positionMs = 199_000))
        shows("Q", state(track("Q", provider = "queue"), positionMs = 199_000))
        shows("Y", state(auto("Y"), positionMs = 199_000))
        player.setRepeat(app.myspoti.api.Repeat.CONTEXT)
        shows("C", state(listSong("C"), repeat = 1))
        delay(400)
        assertTrue(plays().isEmpty(), "${plays()}")
    }
}
