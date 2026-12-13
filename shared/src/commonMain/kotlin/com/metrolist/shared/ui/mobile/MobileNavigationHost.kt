package com.metrolist.shared.ui.mobile

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.ui.navigation.AdaptiveNavigationItem
import com.metrolist.shared.ui.playback.PlaybackControllerPlayerSession
import com.metrolist.shared.viewmodels.PlayerViewModel

internal val LocalMobileNavigationHost = staticCompositionLocalOf<MobileNavigationHost?> { null }

internal interface MobileNavigationHost {
    val bottomInset: Dp
        @Composable get

    @Composable
    fun MenuTheme(
        dark: Boolean,
        content: @Composable () -> Unit,
    )

    @Composable
    fun ScreenTheme(
        route: MobileRoute,
        dark: Boolean,
        content: @Composable () -> Unit,
    )

    @Composable
    fun Content(
        navigation: MobileNavigation,
        render: @Composable (MobileRoute, MobileRouteEntry?) -> Unit,
    )
}

@Composable
internal fun MobileNavigationHost?.OverlayTheme(
    route: MobileRoute,
    dark: Boolean,
    content: @Composable () -> Unit,
) {
    if (this == null) content() else ScreenTheme(route, dark, content)
}

internal class MobilePlayer(
    val session: PlaybackControllerPlayerSession,
    val viewModel: PlayerViewModel,
    val expanded: Boolean,
    val guest: Boolean,
    val show: (Boolean) -> Unit,
    val onSongMenu: (SongItem) -> Unit,
    val onArtist: (String, String) -> Unit,
)

internal class MobileNavigation(
    val player: MobilePlayer?,
    val tabs: List<AdaptiveNavigationItem<MobileRoute>>,
    val selected: MobileRoute,
    val entries: List<MobileRouteEntry>,
    val dark: Boolean,
    val offline: String?,
    val accountLabel: String,
    val accountImage: String?,
    val devtoolsLabel: String?,
    val listenTogetherLabel: String?,
    val shuffleLabel: String,
    val newPlaylistLabel: String,
    val shuffleHome: () -> Unit,
    val createPlaylist: () -> Unit,
    val select: (MobileRoute) -> Unit,
    val popTo: (Int) -> Unit,
    val account: () -> Unit,
    val devtools: () -> Unit,
    val listenTogether: () -> Unit,
)
