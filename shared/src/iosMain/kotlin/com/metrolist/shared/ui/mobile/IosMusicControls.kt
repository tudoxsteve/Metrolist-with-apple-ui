package com.metrolist.shared.ui.mobile

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.UIKitInteropInteractionMode
import androidx.compose.ui.viewinterop.UIKitInteropProperties
import androidx.compose.ui.viewinterop.UIKitView
import com.metrolist.shared.ui.components.MusicControls
import com.metrolist.shared.ui.components.MusicSearchFocus
import com.metrolist.shared.ui.theme.LocalPlatformDensity
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import platform.CoreGraphics.CGRectMake
import platform.UIKit.UIAction
import platform.UIKit.UIColor
import platform.UIKit.UIControlEventValueChanged
import platform.UIKit.UISearchBar
import platform.UIKit.UISearchBarDelegateProtocol
import platform.UIKit.UISearchBarStyle.UISearchBarStyleMinimal
import platform.UIKit.UISwitch
import platform.UIKit.UIView
import platform.darwin.NSObject
import kotlin.math.ceil

private class SearchDelegate(
    val change: (String) -> Unit,
    val submit: (String) -> Unit,
) : NSObject(),
    UISearchBarDelegateProtocol {
    override fun searchBar(
        searchBar: UISearchBar,
        textDidChange: String,
    ) {
        change(textDidChange)
    }

    override fun searchBarSearchButtonClicked(searchBar: UISearchBar) {
        searchBar.resignFirstResponder()
        submit(searchBar.text.orEmpty())
    }
}

@OptIn(ExperimentalForeignApi::class)
internal object IosMusicControls : MusicControls {
    @Composable
    private fun background(color: Color) =
        remember(color) {
            UIColor(
                red = color.red.toDouble(),
                green = color.green.toDouble(),
                blue = color.blue.toDouble(),
                alpha = color.alpha.toDouble(),
            )
        }

    @Composable
    override fun Search(
        query: String,
        placeholder: String,
        change: (String) -> Unit,
        submit: (String) -> Unit,
        modifier: Modifier,
        focus: MusicSearchFocus?,
    ) {
        val onChange by rememberUpdatedState(change)
        val onSubmit by rememberUpdatedState(submit)
        val listener = remember { SearchDelegate({ onChange(it) }, { onSubmit(it) }) }
        val field =
            remember {
                UISearchBar().apply {
                    searchBarStyle = UISearchBarStyleMinimal
                    delegate = listener
                }
            }
        DisposableEffect(field, focus) {
            focus?.focus = { field.becomeFirstResponder() }
            focus?.dismiss = { field.resignFirstResponder() }
            onDispose {
                focus?.focus = null
                focus?.dismiss = null
                field.resignFirstResponder()
            }
        }
        val background = background(MaterialTheme.colorScheme.surface)
        val density = LocalDensity.current
        val system = LocalPlatformDensity.current ?: density
        val height = 56.dp * (system.density / density.density) * system.fontScale.coerceAtLeast(1f)
        UIKitView(
            factory = { field },
            update = {
                it.backgroundColor = background
                it.placeholder = placeholder
                if (it.text.orEmpty() != query && it.searchTextField.markedTextRange == null) it.text = query
            },
            modifier = modifier.fillMaxWidth().height(height),
            properties =
                UIKitInteropProperties(
                    interactionMode = UIKitInteropInteractionMode.NonCooperative,
                    isNativeAccessibilityEnabled = true,
                ),
        )
    }

    @Composable
    override fun Toggle(
        checked: Boolean,
        enabled: Boolean,
        change: ((Boolean) -> Unit)?,
        modifier: Modifier,
    ) {
        val onChange by rememberUpdatedState(change)
        val toggle =
            remember {
                UISwitch().apply {
                    setOn(checked, animated = false)
                    addAction(
                        UIAction.actionWithHandler { action ->
                            (action?.sender as? UISwitch)?.let { onChange?.invoke(it.on) }
                        },
                        forControlEvents = UIControlEventValueChanged,
                    )
                }
            }
        val fill = background(MaterialTheme.colorScheme.surfaceContainer)
        val density = LocalDensity.current
        val scale = (LocalPlatformDensity.current ?: density).density / density.density
        val size =
            remember(toggle, scale) {
                // Leave room for the thumb that draws outside the track during transitions.
                toggle.intrinsicContentSize.useContents { DpSize(ceil((width + 4) * scale).dp, ceil((height + 4) * scale).dp) }
            }
        // For toggleable rows the parent owns both the tap and the accessibility action.
        UIKitView(
            factory = {
                UIView().apply {
                    toggle.intrinsicContentSize.useContents {
                        toggle.setFrame(CGRectMake(2.0, 2.0, width, height))
                    }
                    addSubview(toggle)
                }
            },
            update = {
                // Transparent areas of an interop view otherwise expose the controller background.
                it.backgroundColor = fill
                it.userInteractionEnabled = change != null
                toggle.enabled = enabled
                if (toggle.on != checked) toggle.setOn(checked, animated = toggle.window != null)
            },
            modifier = modifier.size(size),
            properties =
                UIKitInteropProperties(
                    interactionMode = if (change == null) null else UIKitInteropInteractionMode.Cooperative(),
                    isNativeAccessibilityEnabled = change != null,
                ),
        )
    }
}
