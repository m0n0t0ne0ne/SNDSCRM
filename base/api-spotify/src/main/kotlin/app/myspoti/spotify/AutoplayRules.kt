package app.myspoti.spotify

import app.myspoti.api.ItemKind
import app.myspoti.api.NowPlaying
import app.myspoti.api.PlayerState
import app.myspoti.api.Repeat
import app.myspoti.api.Uri

/**
 * SoundScream: the similar songs Spotify plays after a list ends (autoplay). The page still names
 * the list as what plays, but the songs are not in it: one played "in the list" starts the list
 * from its first song. Reported: one or two similar songs, then the playlist again from the top.
 */
internal class AutoplayRules {
    /** "list song" pairs the page marked as autoplay's. Kept: a song put back in the queue loses the mark. */
    private val brought = LinkedHashSet<Pair<Uri, Uri>>()

    /** The list last shown, and whether it was seen with row ids of its own ([OWN_ID]). */
    private var shown: Uri? = null
    private var ownRows = false

    /**
     * [items] of [list], with the similar songs the page left unmarked marked as autoplay's: after a
     * playlist it can go on with them under the playlist's name (seen 24/12). Their row ids tell: a
     * playlist's own rows have 16 characters, the ones Spotify adds 80. Its made-for-you lists have
     * long ids of their own, so a long one counts only in a list that was seen with short ones.
     */
    @Synchronized fun <T : NowPlaying?> marked(list: Uri?, items: List<T>): List<T> {
        if (list != shown) { shown = list; ownRows = false }
        if (list == null) return items
        if (!ownRows) ownRows = items.any { it != null && it.provider != QUEUE && it.provider != AUTOPLAY && it.uid?.length == OWN_ID }
        if (!ownRows) return items
        @Suppress("UNCHECKED_CAST")
        return items.map { if (it != null && it.provider != QUEUE && (it.uid?.length ?: 0) >= ADDED_ID) it.copy(provider = AUTOPLAY) as T else it }
    }

    /** The page shows [items] while [list] plays. */
    @Synchronized fun note(list: Uri?, items: List<NowPlaying?>) {
        if (list == null) return
        items.forEach { if (it?.provider == AUTOPLAY) brought += list to it.uri }
        while (brought.size > MAX) brought.remove(brought.first())
    }

    @Synchronized private fun has(list: Uri, song: Uri) = (list to song) in brought

    /**
     * [song] is not in [list], so it plays alone (Spotify goes on with its similar songs after it).
     * What follows a song played alone comes "in" that song, unmarked. A station, or an [order]
     * that holds the song, does find it.
     */
    fun playsAlone(list: Uri, song: Uri, order: List<Uri>?): Boolean = when {
        list == song || RepeatRules.isStation(list) || order?.contains(song) == true -> false
        else -> list.startsWith(TRACK) || has(list, song)
    }

    /** The page went from a similar song ([before]) back to a song of the list that had ended ([after]). */
    fun startedOver(before: PlayerState?, after: PlayerState?): Boolean {
        val from = before?.item ?: return false
        val to = after?.item ?: return false
        val list = after.contextUri ?: return false
        if (before.contextUri != list || from.uri == to.uri || after.repeat != Repeat.OFF) return false
        if (from.kind != ItemKind.TRACK || to.kind != ItemKind.TRACK) return false
        if (list.startsWith(TRACK)) return to.uri == list
        val similar = from.provider == AUTOPLAY || has(list, from.uri)
        return similar && to.provider != AUTOPLAY && to.provider != QUEUE && !has(list, to.uri)
    }

    companion object {
        const val AUTOPLAY = "autoplay"
        private const val QUEUE = "queue"
        private const val OWN_ID = 16
        private const val ADDED_ID = 80
        private const val TRACK = "spotify:track:"
        private const val MAX = 500
        /** A song left this close to its end ended (the play that avoids an ad comes a little before). */
        const val END_MS = 5_000L
        /** A pick, a step back or a Next this recent explains the change of song. */
        const val MOVE_MS = 10_000L
        const val RADIO_WAIT_MS = 8_000L
    }
}
