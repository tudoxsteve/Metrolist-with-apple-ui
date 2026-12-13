package com.metrolist.shared.ui.mobile

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.UIKitInteropInteractionMode
import androidx.compose.ui.viewinterop.UIKitInteropProperties
import androidx.compose.ui.viewinterop.UIKitViewController
import androidx.compose.ui.window.ComposeUIViewController
import com.metrolist.shared.ui.components.LocalDropdownPresenter
import com.metrolist.shared.ui.theme.IosDensityProvider
import com.metrolist.shared.ui.theme.LocalPlatformDensity
import platform.UIKit.UIViewController

enum class IosTab(
    internal val route: MobileRoute,
) {
    HOME(MobileRoute.Home),
    SEARCH(MobileRoute.Search),
    LIBRARY(MobileRoute.Library),
    EASTER_EGG(MobileRoute.EasterEgg),
}

private fun MobileRoute.tab() = IosTab.entries.first { it.route == this }

@ConsistentCopyVisibility
data class IosNavigationState internal constructor(
    val tabs: List<IosTab>,
    val labels: Map<IosTab, String>,
    val selected: IosTab,
    val path: List<String>,
    val dark: Boolean,
    val offline: String?,
    val shuffleLabel: String,
    val newPlaylistLabel: String,
    val accountLabel: String,
    val accountImage: String?,
    val devtoolsLabel: String?,
    val listenTogetherLabel: String?,
)

private fun MobileNavigation.snapshot() =
    IosNavigationState(
        tabs = tabs.map { it.key.tab() },
        labels = tabs.associate { it.key.tab() to it.label },
        selected = selected.tab(),
        path = entries.map { it.saveableKey },
        dark = dark,
        offline = offline,
        shuffleLabel = shuffleLabel,
        newPlaylistLabel = newPlaylistLabel,
        accountLabel = accountLabel,
        accountImage = accountImage,
        devtoolsLabel = devtoolsLabel,
        listenTogetherLabel = listenTogetherLabel,
    )

private val MobileRoute.groupedBackground: Boolean
    get() = this is MobileRoute.Settings || this == MobileRoute.Integrations

// The outer composition owns the session. Each native destination only renders its own entry.
class IosNavigation internal constructor(
    private val navigation: () -> MobileNavigation,
    private val render: @Composable (MobileRoute, MobileRouteEntry?) -> Unit,
    private val onInset: (Double) -> Unit,
) {
    val player = IosPlayer { navigation().player }
    private var state = navigation().snapshot()
    internal var observer: ((IosNavigationState) -> Unit)? = null

    internal fun publish(next: IosNavigationState) {
        if (next == state) return
        state = next
        observer?.invoke(next)
    }

    fun observe(update: (IosNavigationState) -> Unit) {
        observer = update
        update(state)
    }

    fun select(tab: IosTab) {
        val model = navigation()
        model.tabs.firstOrNull { it.key.tab() == tab }?.let { model.select(it.key) }
    }

    fun pop(
        tab: IosTab,
        from: List<String>,
        depth: Int,
    ) {
        val model = navigation()
        // Ignore callbacks from a previous tab or a cancelled/superseded transition.
        if (model.selected.tab() == tab && depth in 0 until from.size && model.entries.map { it.saveableKey } == from) {
            model.popTo(depth)
        }
    }

    fun shuffleHome() = navigation().shuffleHome()

    fun createPlaylist() = navigation().createPlaylist()

    fun showAccount() = navigation().account()

    fun showDevtools() = navigation().devtools()

    fun showListenTogether() = navigation().listenTogether()

    fun updateBottomInset(points: Double) = onInset(points)

    fun root(tab: IosTab): UIViewController = ComposeUIViewController { IosDensityProvider { render(tab.route, null) } }

    fun groupedBackground(id: String): Boolean =
        navigation()
            .entries
            .firstOrNull { it.saveableKey == id }
            ?.route
            ?.groupedBackground == true

    fun detail(id: String): UIViewController? {
        val entry = navigation().entries.firstOrNull { it.saveableKey == id } ?: return null
        return ComposeUIViewController { IosDensityProvider { render(entry.route, entry) } }
    }
}

internal class IosNavigationHost(
    private val createController: (IosNavigation) -> UIViewController,
    val menus: IosDropdownPresenter,
) : MobileNavigationHost {
    private var bottomInsetPoints by mutableStateOf(0.0)
    override val bottomInset: Dp
        @Composable get() {
            val systemDensity = LocalPlatformDensity.current ?: LocalDensity.current
            return (bottomInsetPoints * systemDensity.density / LocalDensity.current.density).dp
        }

    @Composable
    override fun MenuTheme(
        dark: Boolean,
        content: @Composable () -> Unit,
    ) = IosMusicTheme(dark, content = content)

    @Composable
    override fun ScreenTheme(
        route: MobileRoute,
        dark: Boolean,
        content: @Composable () -> Unit,
    ) = IosMusicTheme(dark, grouped = route.groupedBackground, content = content)

    @Composable
    override fun Content(
        navigation: MobileNavigation,
        render: @Composable (MobileRoute, MobileRouteEntry?) -> Unit,
    ) {
        val model by rememberUpdatedState(navigation)
        val content by rememberUpdatedState(render)
        val bridge =
            remember {
                IosNavigation(
                    navigation = { model },
                    render = { route, entry ->
                        CompositionLocalProvider(LocalDropdownPresenter provides menus) { content(route, entry) }
                    },
                    onInset = { bottomInsetPoints = it },
                )
            }
        BindPlayer(bridge.player, navigation.player)
        val state = navigation.snapshot()
        SideEffect { bridge.publish(state) }
        DisposableEffect(bridge) { onDispose { bridge.observer = null } }
        UIKitViewController(
            factory = { createController(bridge) },
            modifier = Modifier.fillMaxSize(),
            properties =
                UIKitInteropProperties(
                    interactionMode = UIKitInteropInteractionMode.NonCooperative,
                    isNativeAccessibilityEnabled = true,
                ),
        )
    }
}
