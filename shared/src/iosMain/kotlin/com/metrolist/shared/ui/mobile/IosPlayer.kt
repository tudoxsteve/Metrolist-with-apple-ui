package com.metrolist.shared.ui.mobile

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import com.metrolist.shared.api.lyrics.LyricsUtils
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.action_like
import com.metrolist.shared.generated.resources.collapse
import com.metrolist.shared.generated.resources.lyrics
import com.metrolist.shared.generated.resources.lyrics_not_found
import com.metrolist.shared.generated.resources.more_options
import com.metrolist.shared.generated.resources.next
import com.metrolist.shared.generated.resources.now_playing
import com.metrolist.shared.generated.resources.pause
import com.metrolist.shared.generated.resources.play
import com.metrolist.shared.generated.resources.playback_error_no_playable_stream
import com.metrolist.shared.generated.resources.previous
import com.metrolist.shared.generated.resources.queue
import com.metrolist.shared.generated.resources.remove_from_queue
import com.metrolist.shared.generated.resources.repeat
import com.metrolist.shared.generated.resources.shuffle
import com.metrolist.shared.generated.resources.unlike
import com.metrolist.shared.generated.resources.up_next
import com.metrolist.shared.generated.resources.volume
import com.metrolist.shared.model.previewThumbnailUrl
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.settings.displayName
import com.metrolist.shared.state.SongLikeState
import com.metrolist.shared.ui.components.isLikedAsState
import com.metrolist.shared.ui.settings.IosPlayerVisibilityEffect
import org.jetbrains.compose.resources.stringResource

@ConsistentCopyVisibility
data class IosPlaybackLabels internal constructor(
    val nowPlayingLabel: String,
    val playLabel: String,
    val pauseLabel: String,
    val previousLabel: String,
    val nextLabel: String,
    val shuffleLabel: String,
    val repeatLabel: String,
    val lyricsLabel: String,
    val queueLabel: String,
    val actionLikeLabel: String,
    val unlikeLabel: String,
    val moreOptionsLabel: String,
    val collapseLabel: String,
    val volumeLabel: String,
    val removeFromQueueLabel: String,
    val lyricsNotFoundLabel: String,
    val playbackErrorNoPlayableStreamLabel: String,
    val upNextLabel: String,
)

@Composable
private fun playbackLabels() =
    IosPlaybackLabels(
        nowPlayingLabel = stringResource(Res.string.now_playing),
        playLabel = stringResource(Res.string.play),
        pauseLabel = stringResource(Res.string.pause),
        previousLabel = stringResource(Res.string.previous),
        nextLabel = stringResource(Res.string.next),
        shuffleLabel = stringResource(Res.string.shuffle),
        repeatLabel = stringResource(Res.string.repeat),
        lyricsLabel = stringResource(Res.string.lyrics),
        queueLabel = stringResource(Res.string.queue),
        actionLikeLabel = stringResource(Res.string.action_like),
        unlikeLabel = stringResource(Res.string.unlike),
        moreOptionsLabel = stringResource(Res.string.more_options),
        collapseLabel = stringResource(Res.string.collapse),
        volumeLabel = stringResource(Res.string.volume),
        removeFromQueueLabel = stringResource(Res.string.remove_from_queue),
        lyricsNotFoundLabel = stringResource(Res.string.lyrics_not_found),
        playbackErrorNoPlayableStreamLabel = stringResource(Res.string.playback_error_no_playable_stream),
        upNextLabel = stringResource(Res.string.up_next),
    )

@ConsistentCopyVisibility
data class IosArtistLink internal constructor(
    val id: String?,
    val name: String,
)

class IosQueueRow internal constructor(
    val key: Long,
    val title: String,
    val artist: String,
    val artwork: String?,
    val suggested: Boolean,
)

class IosLyricLine internal constructor(
    val text: String,
    val translation: String?,
    val time: Long,
)

@ConsistentCopyVisibility
data class IosPlayerState internal constructor(
    val labels: IosPlaybackLabels,
    val id: String,
    val title: String,
    val artists: List<IosArtistLink>,
    val artwork: String?,
    val expanded: Boolean,
    val locked: Boolean,
    val playing: Boolean,
    val loading: Boolean,
    val failed: Boolean,
    val liked: Boolean,
    val canSkipNext: Boolean,
    val duration: Long,
    val volume: Float,
    val shuffled: Boolean,
    val repeatMode: Int,
    val queueVisible: Boolean,
    val queue: List<IosQueueRow>,
    val queueIndex: Int,
    val lyricsVisible: Boolean,
    val lyricsLoading: Boolean,
    val timed: Boolean,
    val lyricsAutoScroll: Boolean,
    val lyricsClickToSeek: Boolean,
    val lines: List<IosLyricLine>,
)

// Commands always resolve against the current session, including after a queue or account change.
class IosPlayer internal constructor(
    private val current: () -> MobilePlayer?,
) {
    private var state: IosPlayerState? = null
    private var observer: ((IosPlayerState?) -> Unit)? = null
    private var positionObserver: ((Long) -> Unit)? = null

    fun observe(
        update: (IosPlayerState?) -> Unit,
        progress: (Long) -> Unit,
    ) {
        observer = update
        positionObserver = progress
        update(state)
        current()?.let { progress(it.session.currentPosition.value) }
    }

    internal fun publish(next: IosPlayerState?) {
        if (state == next) return
        state = next
        observer?.invoke(next)
    }

    internal fun position(ms: Long) {
        positionObserver?.invoke(ms)
    }

    internal fun detach() {
        observer = null
        positionObserver = null
    }

    private fun unlocked() = current()?.takeUnless { it.guest }

    fun show(expanded: Boolean) {
        current()?.show?.invoke(expanded)
    }

    fun playPause() {
        unlocked()?.viewModel?.togglePlayPause()
    }

    fun next() {
        unlocked()?.viewModel?.next()
    }

    fun previous() {
        unlocked()?.viewModel?.previous()
    }

    fun shuffle() {
        unlocked()?.viewModel?.toggleShuffle()
    }

    fun cycleRepeat() {
        unlocked()?.viewModel?.toggleRepeat()
    }

    fun like() {
        current()?.viewModel?.toggleLike()
    }

    fun setVolume(level: Float) {
        unlocked()?.session?.setVolume(level)
    }

    fun seek(
        fraction: Float,
        duration: Long,
        id: String,
    ) {
        unlocked()?.viewModel?.seekTo(fraction, duration, id)
    }

    fun lyrics(visible: Boolean) {
        current()?.viewModel?.setLyricsVisible(visible)
    }

    fun queue(visible: Boolean) {
        current()?.viewModel?.setQueueVisible(visible)
    }

    fun artist(
        id: String,
        name: String,
    ) {
        current()?.onArtist?.invoke(id, name)
    }

    fun songMenu() {
        val active = current() ?: return
        active.session.currentSong.value
            ?.let(active.onSongMenu)
    }

    fun queueMenu(key: Long) {
        val active = current() ?: return
        active.session.queueSong(key)?.let(active.onSongMenu)
    }

    fun playEntry(key: Long) {
        val active = unlocked() ?: return
        if (active.session.queueSong(key) != null) active.viewModel.playQueueEntry(key)
    }

    fun removeEntry(key: Long) {
        val active = unlocked() ?: return
        active.viewModel.removeQueueEntry(key)?.let { active.viewModel.discardQueueUndo(listOf(it)) }
    }

    fun moveEntry(
        key: Long,
        destination: Long,
    ) {
        unlocked()?.viewModel?.moveQueueEntry(key, destination)
    }
}

@Composable
internal fun BindPlayer(
    bridge: IosPlayer,
    player: MobilePlayer?,
) {
    DisposableEffect(bridge) { onDispose { bridge.detach() } }
    if (player == null) {
        SideEffect { bridge.publish(null) }
        return
    }
    val session = player.session
    val song by session.currentSong.collectAsState()
    val track = song
    if (track == null) {
        SideEffect { bridge.publish(null) }
        return
    }
    val ui by player.viewModel.uiState.collectAsState()
    val duration by session.duration.collectAsState()
    val volume by session.volume.collectAsState()
    val queue by session.queueState.collectAsState()
    val loading by session.isPlaybackLoading.collectAsState()
    val next by session.canSkipNext.collectAsState()
    val playing by session.isPlaying.collectAsState()
    val repeatMode by session.repeatMode.collectAsState()
    val shuffled by session.shuffleModeEnabled.collectAsState()
    val liked = SongLikeState.isLikedAsState(track.id)
    val metadata = ui.currentSong?.takeIf { it.id == track.id }
    val showLyrics = player.expanded && ui.isLyricsVisible
    val showQueue = player.expanded && ui.isQueueVisible
    IosPlayerVisibilityEffect(player.expanded, showLyrics, false, playing)
    LaunchedEffect(session, player.expanded, track.id) {
        if (player.expanded) session.currentPosition.collect { bridge.position(it) }
    }
    LaunchedEffect(metadata?.id, showLyrics, Settings.shared.preferWordSyncedLyrics) {
        if (metadata != null && showLyrics) player.viewModel.loadLyrics(metadata)
    }
    val rows =
        remember(queue, showQueue) {
            if (!showQueue) {
                emptyList()
            } else {
                queue.entries.mapIndexed { index, entry ->
                    val item = entry.song
                    IosQueueRow(
                        entry.key,
                        item.title,
                        item.artists.joinToString { it.displayName },
                        item.previewThumbnailUrl,
                        index >= queue.playbackQueueSize,
                    )
                }
            }
        }
    val offset = LyricsUtils.combinedLyricsOffsetMs(ui.lyricsOffsetMs, Settings.shared.globalLyricsOffsetMs)
    val timed = remember(showLyrics, ui.lyrics) { showLyrics && LyricsUtils.hasPlaybackTiming(ui.lyrics) }
    val lines =
        remember(ui.lyrics, offset, showLyrics, metadata?.id) {
            if (!showLyrics || metadata == null) {
                emptyList()
            } else {
                ui.lyrics.filter { it.text.isNotBlank() }.map {
                    IosLyricLine(it.text, it.translatedText, LyricsUtils.lyricsSeekPositionForOffset(it.time, offset))
                }
            }
        }
    val state =
        IosPlayerState(
            labels = playbackLabels(),
            id = track.id,
            title = metadata?.title ?: track.title,
            artists =
                remember(metadata?.artists, track.artists) {
                    (metadata?.artists ?: track.artists).map { IosArtistLink(it.id, it.displayName) }
                },
            artwork = metadata?.displayThumbnail ?: track.previewThumbnailUrl,
            expanded = player.expanded,
            locked = player.guest,
            playing = playing,
            loading = loading,
            failed = ui.error != null,
            liked = liked,
            canSkipNext = next,
            duration = if (ui.isLive) 0 else duration,
            volume = volume,
            shuffled = shuffled,
            repeatMode = repeatMode,
            queueVisible = showQueue,
            queue = rows,
            queueIndex = queue.currentIndex,
            lyricsVisible = showLyrics,
            lyricsLoading = ui.isLyricsLoading,
            timed = timed,
            lyricsAutoScroll = Settings.shared.lyricsAutoScroll,
            lyricsClickToSeek = Settings.shared.lyricsClickToSeek,
            lines = lines,
        )
    SideEffect { bridge.publish(state) }
}
