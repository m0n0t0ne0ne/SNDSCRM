package com.music.spotui.ui.viewmodel

import com.music.spotui.di.Graph
import android.content.Context
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.music.spotui.data.api.Response
import com.music.spotui.data.entity.SongsModel
import com.music.spotui.di.CurrentSongState
import com.music.spotui.di.SongPlayer
import com.music.spotui.ui.navigation.artistRoute
import com.music.spotui.ui.repository.AppRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

class PlayerViewModel constructor(private val currentSongState: CurrentSongState = Graph.currentSongState, private val repository: AppRepository = Graph.repository) : ViewModel(){

    val currentSongTitle: State<String> get() = currentSongState.title
    val currentSongSinger: State<String> get() = currentSongState.singer
    val currentSongCoverUri: State<String> get() = currentSongState.coverUri
    val currentSongPlayingState: State<Boolean> get() = currentSongState.playingState
    val currentSongIndex : State<Int> get() = currentSongState.songIndex
    val currentSongAlbum : State<String> get() = currentSongState.album

    val currentSongId : State<Int> get() = currentSongState.songId

    val queue : State<List<SongsModel>> get() = currentSongState.queue

    fun updateQueue(songs: List<SongsModel>) = currentSongState.updateQueue(songs)

    /** "Play next" / "Add to queue": Spotify's own queue. */
    fun playNext(song: SongsModel) = SongPlayer.playNext(song.spotifyTrackId)

    fun addToQueue(song: SongsModel): Boolean {
        if (song.spotifyTrackId.isBlank()) return false
        SongPlayer.addToQueue(song.spotifyTrackId)
        return true
    }


    val shuffleState = currentSongState.shuffle
    val repeatState = currentSongState.repeat
    val likeState = currentSongState.likeState


    private val _songs : MutableStateFlow<Response<List<SongsModel>>> = MutableStateFlow(Response.Loading())
    val songs : StateFlow<Response<List<SongsModel>>> = _songs

    val playingArtist by mutableStateOf(currentSongSinger.value)




    //val songsResponse = (songs.value as Response.Success).data

    // Resolve where we currently are in the queue. The stored index can be stale
    // (e.g. queue swapped out), so match by song id first and fall back to the index.
    private fun currentPositionIn(queueSongs: List<SongsModel>): Int {
        val byId = queueSongs.indexOfFirst { it.id == currentSongId.value }
        if (byId >= 0) return byId
        return currentSongIndex.value.coerceIn(0, queueSongs.size - 1)
    }

    // Spotify owns the queue (context + autoplay): skip in the engine.
    fun playNextSongs(queueSongs : List<SongsModel>, context: Context) {
        SongPlayer.swipeNext()
    }

    /**
     * Opens the artist page for a track: resolves the EXACT artist (name + id)
     * from the track's Spotify id when available, so a display name like "RAM"
     * can't fuzzy-match to "Rammstein". Falls back to the display name.
     */
    /** "Go to song radio": opens the track's radio, Spotify's station playlist. */
    fun goToSongRadio(trackId: String, title: String, navigate: (route: String) -> Unit, onFailed: () -> Unit) {
        viewModelScope.launch {
            val id = com.music.spotui.di.Graph.api.radioPlaylistId("spotify:track:$trackId")
            if (id.isNullOrBlank()) onFailed()
            else navigate(com.music.spotui.ui.navigation.playlistRoute(id, title))
        }
    }

    /** The song's artist page; a song by several artists asks which one first (see ArtistChooser). */
    fun goToArtist(trackId: String, fallbackName: String, navigate: (route: String) -> Unit) =
        com.music.spotui.ui.components.ArtistChooser.goForTrack(trackId, fallbackName, navigate)

    /**
     * Play the track at an absolute [index] in [queueSongs]. Used by the now-playing
     * swipe pager, where the artwork follows the finger and settles on a chosen page.
     * No-op if [index] is already the current track (prevents a feedback replay when
     * the pager is merely snapping to reflect an external track change).
     */
    fun playSongAt(queueSongs: List<SongsModel>, index: Int, context: Context) {
        if (index !in queueSongs.indices) return
        val song = queueSongs[index]
        if (song.id == currentSongId.value) return
        updateSongState(song.coverUri, song.title, song.singer, true, song.id, index, song.album)
        SongPlayer.playSong(song.url, context, songs = queueSongs)
    }

    fun playPreviousSong(queueSongs : List<SongsModel>, context: Context) {
        SongPlayer.previous()
    }

    private fun fetchSongs() = viewModelScope.launch(Dispatchers.IO) {

        repository.provideSongs().collect { songs ->
            _songs.value = songs as Response<List<SongsModel>>

        }
    }
    fun formatDuration(durationMillis: Long): String {
        val minutes = TimeUnit.MILLISECONDS.toMinutes(durationMillis)
        val seconds = TimeUnit.MILLISECONDS.toSeconds(durationMillis) - TimeUnit.MINUTES.toSeconds(minutes)
        return String.format("%01d:%02d", minutes, seconds)
    }
    fun updateSongState(coverUri: String, title: String, singer: String, playingState: Boolean, songId : Int, songIndex : Int = 0, album : String = "") {
        currentSongState.updateSongState(coverUri, title, singer, playingState, songId, songIndex, album)
    }

    // Shuffle / repeat / like are Spotify's: toggle them in the engine and show
    // the new value right away (the engine status confirms it shortly after).
    fun updateShuffleState(shuffleState : Boolean){
        SongPlayer.setShuffle(shuffleState)
        currentSongState.shuffle.value = shuffleState
    }
    fun updateRepeatState(repeatState : Boolean){
        SongPlayer.setRepeat(repeatState)
        currentSongState.updateRepeatState(repeatState)
    }
    fun updateLikeState(likeState : Boolean){
        SongPlayer.setLiked(likeState)
    }
}


internal fun confirmedTrackIdFromUri(uri: String): String =
    if (uri.startsWith("spotify:track:")) uri.removePrefix("spotify:track:") else ""

/** CurrentSongState uses this canonical id after the engine confirms a track. */
internal fun confirmedTrackIdForDisplay(uri: String, displayedSongId: Int): String {
    val trackId = confirmedTrackIdFromUri(uri)
    val confirmedSongId = ("track:$trackId").hashCode() and 0x7fffffff
    return trackId.takeIf { it.isNotBlank() && confirmedSongId == displayedSongId }.orEmpty()
}
